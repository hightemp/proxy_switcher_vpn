# Country presets data (IMP-13, TASK-240)

`build_routing_data.py` builds `app/src/main/assets/routing/` from two sources:

| Source | License | Used for |
|---|---|---|
| [DB-IP IP to Country Lite](https://db-ip.com/db/download/ip-to-country-lite) (CSV, monthly) | CC BY 4.0, attribution "IP Geolocation by DB-IP" with a link | IPv4 ranges per country |
| [v2fly/domain-list-community](https://github.com/v2fly/domain-list-community) | MIT | extended domain lists for RU (`category-ru`), IR (`category-ir`), CN (`geolocation-cn`, `tld-cn`) |

MaxMind GeoLite2 is not used: its EULA requires deleting old database
versions within 30 days of a new release, which a database bundled in the APK
cannot do (TASK-236).

Every country gets its national TLDs (ISO code plus the IDN TLDs listed in
`EXTRA_TLDS`, converted to punycode by the script). Entries a v2fly list tags
`@!<cc>` (hosted outside that country) are dropped.

## Update

```bash
mkdir -p /tmp/routing-data && cd /tmp/routing-data
curl -LO https://download.db-ip.com/free/dbip-country-lite-YYYY-MM.csv.gz
git clone --depth 1 https://github.com/v2fly/domain-list-community.git
cd -   # back to the repository root
python3 -I tools/routing-data/build_routing_data.py \
  --dbip /tmp/routing-data/dbip-country-lite-YYYY-MM.csv.gz --dbip-version YYYY-MM \
  --v2fly /tmp/routing-data/domain-list-community \
  --v2fly-commit "$(git -C /tmp/routing-data/domain-list-community rev-parse HEAD)" \
  --out app/src/main/assets/routing
```

Then run `./gradlew testDebugUnitTest` (checks every domain file and the
checksums in `provenance.json`) and the instrumented `CountryRuleSetCheckTest`
(libbox loads every `.srs` file).

## Format of `ip/<cc>.srs`

sing-box binary rule-set: `SRS`, version byte, then a zlib stream with one
default rule holding an `ip_cidr` item (IP set version 1, `uint64` range
count, each range as `uvarint(4) + from` and `uvarint(4) + to`), the final
marker `0xFF` and `invert = false`. Layout from sing-box
`common/srs/binary.go` and `ip_set.go` at the embedded version.
