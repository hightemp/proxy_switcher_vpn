# Routing rules

Routing rules decide, per connection, whether traffic goes through the
selected route (a proxy or Direct), directly to the internet, through another
proxy, or nowhere. They are configured on the **Routing** screen (the fork icon
in the Home top bar) and apply in both proxy mode and Direct mode.

Without rules the VPN behaves exactly as before: every connection uses the
selected route. The generated sing-box config is then byte-identical to the one
of a build without routing (checked by a golden test).

## Overview

```text
Android apps
   │
   ├─ app set to Direct ──────────────► outside the VPN (never sees any rule)
   ├─ local network address ──────────► outside the VPN (setting, on by default)
   ▼
TUN ─► sing-box ─► 1. safety rules (DNS hijack, private DNS reject, UDP/443 drop)
                   2. app rules               (by app UID)
                   3. domain lists            (in list order)
                   4. country domains         (national TLDs, curated lists)
                   5. country IP ranges       (DB-IP)
                   6. selected route          (proxy or Direct)
```

The first rule that matches wins. Rules never re-enable QUIC or private DNS:
the safety rules always come first.

## Master switch

`Routing rules` on the Routing screen turns all rules on or off at once
(default: off). Rules stay stored while the switch is off. Home shows
"Routing rules: On, active rules: N" while it is on, and Diagnostics has a
"Routing rules" row.

Changing a rule, a list, a country or the switch while the VPN runs re-applies
the route immediately (the log shows "route switch request").

## Targets

Every rule has one target:

| Target | Effect |
|---|---|
| Main route | No rule; the app follows the selected route (apps only). |
| Direct | Straight to the internet through the device's network. For apps: the app is removed from the VPN. |
| A proxy from the list | Through that proxy, whatever the selected route is. |
| Block | Connection refused. |
| Off | No preset (countries only). |

### Fail-closed

A rule never falls back to Direct or to the main route:

- If the rule's proxy is **deleted or disabled**, the rule blocks. The Routing
  screen shows "Proxy deleted (blocked)" and a warning with the number of such
  rules. Deleting a proxy that rules use asks for confirmation first.
- If the rule's proxy is **unreachable** when the VPN starts, the VPN still
  starts (only the main route is required). Home shows "Proxies used by routing
  rules are unavailable: …" and that traffic fails until the proxy comes back.
- An SSH proxy without a confirmed server key cannot be used by a rule; its
  rules block.
- If the rules cannot be read at start, the VPN does not start.

## Apps

Each app can get its own target. The list shows installed apps with icons,
search, and a "Show system apps" switch. Apps with a rule are listed first; an
uninstalled app with a rule stays in the list as "Not installed".

- **Direct** removes the app from the VPN (`VpnService.Builder.addDisallowedApplication`).
  The app then bypasses **every** other rule, including blocked domains and
  countries, and uses the device's DNS.
- **A proxy** or **Block** keeps the app in the VPN and matches its traffic by
  the app's UID (sing-box `user_id`). The UID is read from `PackageManager` at
  each start. `user_id` is used instead of `package_name` because on Android 7–9
  sing-box finds connection owners through procfs, which yields only the UID.
- DNS queries of an app are not matched by app rules (Android resolves names on
  the app's behalf); they follow domain rules or the main route.
- The app list needs `QUERY_ALL_PACKAGES`.

## Domain lists

Named lists, each with a target and an on/off switch, applied top to bottom.
One rule per line:

| Line | Matches |
|---|---|
| `example.com`, `.example.com`, `*.example.com`, `domain:example.com` | the name and all its subdomains, not `badexample.com` |
| `full:api.example.com` | exactly this name |
| `keyword:google` | names containing the text |
| `regexp:^cdn\d+\.example\.net$` | names matching the RE2 expression |
| `# comment` | ignored (also after a rule) |

Names are lower-cased; international names are converted to punycode
(`пример.рф` → `xn--e1afmkfd.xn--p1ai`). The editor shows errors per line while
typing. A list with errors is not applied (the VPN logs that it was skipped).
Limits: 5,000 rules per list, 253 characters per name, 1,000 per regular
expression.

Regular expressions must be valid for Go RE2 (sing-box): lookahead,
lookbehind, backreferences, atomic groups and possessive quantifiers are
rejected in the editor. Otherwise sing-box would refuse the whole config.

### How a domain is known

The VPN sees IP connections. sing-box learns the name from the TLS SNI or the
HTTP `Host` header ("sniffing"). Connections without a readable name (Encrypted
Client Hello, plain TCP protocols) cannot match domain rules; they fall through
to country IP ranges and the main route.

## Countries

Presets for every country in the bundled data (246). A preset matches:

1. the country's **national TLDs**: the ISO code (`de`) plus IDN TLDs where they
   exist (`рф`, `укр`, `қаз`, `中国`, …), and for GB also `uk`;
2. for **Russia, Iran and China**, a curated list of local sites
   (v2fly `category-ru`, `category-ir`, `geolocation-cn`);
3. the country's **IPv4 ranges** (DB-IP "IP to Country Lite").

Domain parts of all presets apply before IP parts, so `shop.de` with
Germany → Direct goes directly even when its server is hosted elsewhere. IP data
is approximate: CDNs and cloud hosting place many sites in other countries.

Data lives in `app/src/main/assets/routing/` and is rebuilt with
`tools/routing-data/build_routing_data.py` (see its README). The IP ranges are
sing-box binary rule-sets; a preset's file is copied to the app's private
storage the first time it is used. `provenance.json` records source versions
and checksums, and a unit test verifies them.

Attribution: IP Geolocation by [DB-IP](https://db-ip.com) (CC BY 4.0); domain
lists from [v2fly/domain-list-community](https://github.com/v2fly/domain-list-community) (MIT).

## DNS

DNS follows domain rules only:

| Matching rule | DNS server |
|---|---|
| domain list or country domains → Direct | DoH (`1.1.1.1`) sent directly |
| domain list or country domains → proxy X | DoH sent through proxy X |
| domain list or country domains → Block | query refused |
| anything else (incl. app rules, country IP ranges) | DoH through the main route, as without rules |

App rules and IP rule-sets are never used in DNS rules: app rules do not match
DNS queries, and an IP rule-set in a DNS rule would send every query to that
rule's server first (found in TASK-236), which would leak names past the proxy.

## Local networks

Settings → "Local networks bypass VPN" (default on) keeps these destinations
out of the VPN so routers, printers and casting keep working:
`10.0.0.0/8`, `172.16.0.0/12`, `192.168.0.0/16`, `169.254.0.0/16`,
`224.0.0.0/4`, `255.255.255.255`. CGNAT (`100.64.0.0/10`) is not included.
It is implemented as TUN routes (the IPv4 space minus these ranges), so it works
on every Android version and multicast/broadcast never enter the VPN.

## Export and import

Proxy list → Export → "Include routing rules" adds the rules, the master switch
and the local networks option to the file:

```json
{
  "proxies": [ ... ],
  "routing": {
    "enabled": true,
    "bypassLocalNetworks": true,
    "apps": [{ "package": "org.telegram.messenger", "target": { "kind": "PROXY", "proxy": { "type": "SOCKS5", "host": "proxy.example", "port": 1080, "username": "user" } } }],
    "domainLists": [{ "name": "Work", "enabled": true, "target": { "kind": "DIRECT" }, "rules": "corp.example" }],
    "countries": [{ "code": "RU", "enabled": true, "target": { "kind": "BLOCK" } }]
  }
}
```

- Proxies are referenced by type, host, port and username, never by database id
  or password.
- Without the switch the file stays the plain proxy array that the original
  Proxy Switcher can read.
- Importing a file with rules asks **Merge** (keep your rules, overwrite those
  with the same app, list name or country), **Replace** (delete your rules
  first) or **Skip**. A referenced proxy that is not found becomes Block; the
  import reports how many rules that affected.

## Diagnostics and logs

- Diagnostics: "Routing rules" row and the masked config preview with the
  generated rules.
- Logs at start: "Routing rules: N active; … app rules, … apps outside VPN, …
  domain lists, … countries, … extra proxies", plus warnings for skipped
  uninstalled apps, lists with errors, unknown countries and unavailable
  proxies. Secrets of every proxy used by rules are masked.
- Per-connection routing decisions are not logged.

## Limitations

- Domain rules need a readable name (TLS SNI or HTTP `Host`).
- Country IP data is approximate and updated with app releases only.
- App rules cover the primary user's apps; work profile apps are not listed.
- Direct apps bypass the VPN entirely, including Block rules.
- Proxies used only by rules are checked at start but not monitored; the
  upstream monitor watches the main route.

## Implementation map

| Part | Code |
|---|---|
| Storage (Room v5, DataStore switch) | `data/local/RoutingEntities.kt`, `RoutingDao.kt`, `data/repository/RoutingRepository.kt` |
| Rule model and plan | `vpn/routing/RoutingRules.kt`, `RoutingPlan.kt`, `RoutingPlanBuilder.kt` |
| Domain line parser | `vpn/routing/DomainRuleParser.kt` |
| Countries | `vpn/routing/CountryCatalog.kt`, `AndroidCountryData.kt`, `assets/routing/` |
| sing-box config | `vpn/singbox/SingBoxConfig.kt`, `SingBoxConfigGenerator.kt` |
| Start, checks, TUN exclusions | `service/VpnRuntimeController.kt`, `vpn/ProxyVpnService.kt` |
| LAN routes | `vpn/tun/TunConfig.kt`, `Ipv4Cidr.kt` |
| UI | `ui/screens/RoutingScreen.kt`, `ui/viewmodel/RoutingViewModel.kt` |
| Export/import | `utils/RoutingTransfer.kt`, `utils/ProxyTransfer.kt` |

Design decisions and test results: IMP-13 in [IMPROVEMENT_PLAN.md](IMPROVEMENT_PLAN.md)
and TASK-236…241 in [TASKS.md](../TASKS.md).
