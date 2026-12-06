#!/usr/bin/env python3
"""Builds the built-in country presets for routing rules (IMP-13, TASK-240).

Inputs (downloaded by hand, see README.md next to this script):
  --dbip   DB-IP "IP to Country Lite" CSV (.csv or .csv.gz), CC BY 4.0
  --v2fly  checkout of github.com/v2fly/domain-list-community (MIT)
Output (committed to the app):
  <out>/ip/<cc>.srs      IPv4 ranges of the country as a sing-box binary rule-set
  <out>/domains/<cc>.txt extended domain list (RU, IR, CN) in the app's list syntax
  <out>/index.json       countries with their national TLDs and optional domain file
  <out>/provenance.json  source versions and SHA-256 of every output file

Only the IPv4 part of the IP data is used: the VPN is IPv4-only.
"""
import argparse, csv, gzip, hashlib, io, ipaddress, json, os, re, struct, sys, zlib

SRS_MAGIC = b"SRS"
SRS_VERSION = 2              # sing-box RuleSetVersion2; IP sets are encoded the same in every version
RULE_DEFAULT = 0
ITEM_IP_CIDR = 6             # ruleItemIPCIDR in sing-box common/srs/binary.go
ITEM_FINAL = 0xFF

# Countries with a country-wide v2fly list; entries tagged "@!<cc>" (hosted abroad) are dropped.
V2FLY_LISTS = {"RU": ["category-ru"], "IR": ["category-ir"], "CN": ["geolocation-cn", "tld-cn"]}
# National TLDs besides the lower-case ISO code (Unicode, converted to punycode below).
EXTRA_TLDS = {
    "GB": ["uk"], "RU": ["su", "рф"], "UA": ["укр"], "BY": ["бел"], "KZ": ["қаз"], "RS": ["срб"],
    "MK": ["мкд"], "MN": ["мон"], "BG": ["бг"], "GR": ["ελ"], "CN": ["中国", "中國"], "HK": ["香港"],
    "TW": ["台灣", "台湾"], "KR": ["한국"], "TH": ["ไทย"], "SG": ["新加坡"], "IN": ["भारत"],
    "IR": ["ایران"], "EG": ["مصر"], "SA": ["السعودية"], "AE": ["امارات"], "AM": ["հայ"], "GE": ["გე"],
}


def uvarint(value):
    out = bytearray()
    while True:
        byte = value & 0x7F
        value >>= 7
        if value:
            out.append(byte | 0x80)
        else:
            out.append(byte)
            return bytes(out)


def srs_ip_set(ranges):
    """One default rule with an ip_cidr item holding merged [from, to] IPv4 ranges."""
    body = bytearray(uvarint(1))                        # rule count
    body.append(RULE_DEFAULT)
    body.append(ITEM_IP_CIDR)
    body.append(1)                                      # IP set version
    body += struct.pack(">Q", len(ranges))
    for start, end in ranges:
        for value in (start, end):
            body += uvarint(4) + value.to_bytes(4, "big")
    body.append(ITEM_FINAL)
    body.append(0)                                      # invert = false
    return SRS_MAGIC + bytes([SRS_VERSION]) + zlib.compress(bytes(body), 9)


def read_dbip(path):
    opener = gzip.open if path.endswith(".gz") else open
    countries = {}
    with opener(path, "rt", encoding="utf-8") as handle:
        for start, end, code in csv.reader(handle):
            if ":" in start or code in ("ZZ", ""):
                continue
            countries.setdefault(code, []).append(
                (int(ipaddress.IPv4Address(start)), int(ipaddress.IPv4Address(end))))
    merged = {}
    for code, ranges in countries.items():
        ranges.sort()
        out = []
        for start, end in ranges:
            if out and start <= out[-1][1] + 1:
                out[-1] = (out[-1][0], max(out[-1][1], end))
            else:
                out.append((start, end))
        merged[code] = out
    return merged


LINE = re.compile(r"^(?:(domain|full|keyword|regexp|include):)?(\S+)((?:\s+[@&]\S+)*)\s*$")


def v2fly_entries(data_dir, name, seen=None):
    """Yields (kind, value, attrs) of a list with includes resolved."""
    seen = set() if seen is None else seen
    if name in seen:
        return
    seen.add(name)
    with open(os.path.join(data_dir, name), encoding="utf-8") as handle:
        for raw in handle:
            line = raw.split("#", 1)[0].strip()
            if not line:
                continue
            match = LINE.match(line)
            if not match:
                raise SystemExit(f"{name}: cannot parse {line!r}")
            kind, value, tail = match.group(1) or "domain", match.group(2), match.group(3)
            attrs = [token[1:] for token in tail.split() if token.startswith("@")]
            if kind == "include":
                required = [a for a in attrs if not a.startswith("-")]
                excluded = [a[1:] for a in attrs if a.startswith("-")]
                for entry in v2fly_entries(data_dir, value, seen):
                    if all(a in entry[2] for a in required) and not any(a in entry[2] for a in excluded):
                        yield entry
            else:
                yield kind, value.lower() if kind != "regexp" else value, attrs


def domain_text(data_dir, code, lists):
    lines = []
    for name in lists:
        for kind, value, attrs in v2fly_entries(data_dir, name):
            if f"!{code.lower()}" in attrs:
                continue
            lines.append(value if kind == "domain" else f"{kind}:{value}")
    unique = list(dict.fromkeys(lines))
    return "\n".join(unique) + "\n"


def tlds(code):
    names = [code.lower()] + EXTRA_TLDS.get(code, [])
    return list(dict.fromkeys(name.encode("idna").decode("ascii") for name in names))


def sha256(path):
    return hashlib.sha256(open(path, "rb").read()).hexdigest()


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--dbip", required=True)
    parser.add_argument("--dbip-version", required=True, help="e.g. 2026-12")
    parser.add_argument("--v2fly", required=True)
    parser.add_argument("--v2fly-commit", required=True)
    parser.add_argument("--out", required=True)
    args = parser.parse_args()

    ip = read_dbip(args.dbip)
    os.makedirs(os.path.join(args.out, "ip"), exist_ok=True)
    os.makedirs(os.path.join(args.out, "domains"), exist_ok=True)
    countries = []
    for code in sorted(ip):
        with open(os.path.join(args.out, "ip", f"{code.lower()}.srs"), "wb") as handle:
            handle.write(srs_ip_set(ip[code]))
        entry = {"code": code, "tlds": tlds(code)}
        if code in V2FLY_LISTS:
            name = f"domains/{code.lower()}.txt"
            with open(os.path.join(args.out, name), "w", encoding="utf-8") as handle:
                handle.write(domain_text(os.path.join(args.v2fly, "data"), code, V2FLY_LISTS[code]))
            entry["domains"] = name
        countries.append(entry)
    with open(os.path.join(args.out, "index.json"), "w", encoding="utf-8") as handle:
        json.dump({"version": 1, "countries": countries}, handle, ensure_ascii=False, indent=1)
        handle.write("\n")

    files = {}
    for root, _, names in os.walk(args.out):
        for name in sorted(names):
            if name == "provenance.json":
                continue
            path = os.path.join(root, name)
            files[os.path.relpath(path, args.out)] = sha256(path)
    provenance = {
        "dbip": {"name": "DB-IP IP to Country Lite", "version": args.dbip_version,
                 "license": "CC BY 4.0", "url": "https://db-ip.com/db/download/ip-to-country-lite",
                 "sha256": sha256(args.dbip)},
        "v2fly": {"name": "v2fly/domain-list-community", "commit": args.v2fly_commit, "license": "MIT",
                  "url": "https://github.com/v2fly/domain-list-community"},
        "files": dict(sorted(files.items())),
    }
    with open(os.path.join(args.out, "provenance.json"), "w", encoding="utf-8") as handle:
        json.dump(provenance, handle, indent=1)
        handle.write("\n")
    print(f"{len(countries)} countries, {sum(len(r) for r in ip.values())} IPv4 ranges")


if __name__ == "__main__":
    sys.exit(main())
