<p align="center">
  <img src="../proxy_switcher_vpn_logox1254.png" width="120" alt="Proxy Switcher VPN" />
</p>

<h1 align="center">Proxy Switcher VPN</h1>

<p align="center">
  <a href="https://github.com/hightemp/proxy_switcher_vpn/releases/latest"><img src="https://img.shields.io/github/v/release/hightemp/proxy_switcher_vpn" alt="GitHub release (latest SemVer)" /></a>
  <a href="https://github.com/hightemp/proxy_switcher_vpn/releases"><img src="https://img.shields.io/github/downloads/hightemp/proxy_switcher_vpn/total" alt="GitHub all releases" /></a>
  <a href="https://github.com/hightemp/proxy_switcher_vpn/actions/workflows/android-ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/hightemp/proxy_switcher_vpn/android-ci.yml?branch=main&amp;label=ci" alt="Android CI" /></a>
  <a href="../LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0--or--later-blue" alt="License: GPL-3.0-or-later" /></a>
  <a href="https://developer.android.com/about/versions/nougat"><img src="https://img.shields.io/badge/android-7.0%2B-3DDC84?logo=android&amp;logoColor=white" alt="Android 7.0+" /></a>
  <a href="https://kotlinlang.org/"><img src="https://img.shields.io/badge/kotlin-2.0.0-7F52FF?logo=kotlin&amp;logoColor=white" alt="Kotlin" /></a>
  <a href="https://github.com/SagerNet/sing-box/tree/83b73048ff772b919af18653b78ffeaa2d48b66e"><img src="https://img.shields.io/badge/sing--box-1.13.13-2F80ED" alt="sing-box 1.13.13" /></a>
  <img src="https://asdertasd.site/counter/proxy_switcher_vpn" alt="Statistics" />
</p>

<p align="center"><b>English</b> · <a href="README.ru.md">Русский</a> · <a href="README.uk.md">Українська</a> · <a href="README.de.md">Deutsch</a> · <a href="README.fr.md">Français</a> · <a href="README.es.md">Español</a> · <a href="README.it.md">Italiano</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.pl.md">Polski</a> · <a href="README.zh-CN.md">简体中文</a> · <a href="README.ja.md">日本語</a> · <a href="README.ko.md">한국어</a></p>

Android app for running a local VPN that routes device traffic through the
selected upstream proxy or through explicit Direct mode.

The app does not change Android system proxy settings. It uses `VpnService`
and an embedded sing-box core.

Supported upstreams: SOCKS5, HTTP, HTTPS (HTTP CONNECT over TLS) and SSH servers.

## Routing

Routing rules send chosen apps, domains and countries directly, through
another proxy, or block them:

- apps: Direct (outside the VPN), another proxy or Block;
- domain lists with `example.com`, `full:`, `keyword:` and `regexp:` lines;
- countries: national domains and IP ranges for 246 countries (DB-IP), plus
  site lists for Russia, Iran and China;
- local networks (10.x, 172.16–31.x, 192.168.x) bypass the VPN by default.

Rules fail closed: a rule whose proxy is gone blocks instead of falling back.
See [how routing works](ROUTING.md).

## Screenshots

Captured from the debug app (v0.6.0) on Android API 35. Proxy profiles use only
reserved TEST-NET addresses and contain no credentials; proxy check results are
sample data.

<table>
  <tr>
    <th>Home — VPN running</th>
    <th>Proxy profiles</th>
  </tr>
  <tr>
    <td align="center"><img src="screenshots/home.png" width="320" alt="Home — VPN running" /></td>
    <td align="center"><img src="screenshots/proxies.png" width="320" alt="Proxy profiles" /></td>
  </tr>
  <tr>
    <th>Add proxy</th>
    <th>VPN diagnostics</th>
  </tr>
  <tr>
    <td align="center"><img src="screenshots/add-proxy.png" width="320" alt="Add proxy" /></td>
    <td align="center"><img src="screenshots/diagnostics.png" width="320" alt="VPN diagnostics" /></td>
  </tr>
  <tr>
    <th>Routing rules</th>
    <th>Filtered VPN logs</th>
  </tr>
  <tr>
    <td align="center"><img src="screenshots/routing.png" width="320" alt="Routing rules" /></td>
    <td align="center"><img src="screenshots/logs.png" width="320" alt="Filtered VPN logs" /></td>
  </tr>
</table>

## Languages

The app is available in English, Russian, Ukrainian, German, French, Spanish,
Italian, Portuguese (Brazil), Polish, Chinese (Simplified), Japanese and
Korean. It follows the system language; you can also pick a language in
Settings → Language or, on Android 13+, in the system per-app language
settings. Log entries and technical diagnostic values stay in English so bug
reports are easy to read.

## sing-box core

The app embeds `libbox.aar` built from this sing-box revision:

- Version: [`v1.13.13`](https://github.com/SagerNet/sing-box/releases/tag/v1.13.13)
- Commit: [`83b73048ff772b919af18653b78ffeaa2d48b66e`](https://github.com/SagerNet/sing-box/tree/83b73048ff772b919af18653b78ffeaa2d48b66e)

The values come from `gradle/libbox.properties`, which the build verifies.

## Limits

- IPv4 only;
- IPv6 is explicitly unsupported;
- UDP/443 is blocked by default to avoid QUIC/HTTP3 bypass;
- domain rules need a TLS SNI or HTTP `Host`; country IP data is approximate;
- an SSH upstream carries TCP only, and its server key must be confirmed in the proxy editor before the first start; a changed server key stops the VPN;
- if the selected upstream proxy remains unavailable after retries, VPN stops
  fail-closed;
- Direct mode is explicit and is never used as a silent fallback;
- proxy passwords must be masked in UI, logs, and diagnostics.

## Keeping the VPN running

Android, and Samsung One UI in particular, can kill the app process in the
background. To keep the VPN up:

- allow the app to run in background (Home shows an "Allow" warning while it
  is battery-optimized); on Samsung also remove it from Sleeping apps;
- optionally enable Always-on VPN in Android VPN settings (Settings dialog →
  Always-on VPN). With "Block connections without VPN" this works as a kill
  switch: no traffic leaves the device while the VPN is down.

If the process is killed while the VPN is enabled, the app restores the VPN
within a minute or two. Diagnostics shows the last VPN stop reason and the last
app exit reason.

## Build

```bash
make test
make build-local
```

The first build downloads the pinned sing-box/libbox AAR (about 97 MB) into
the Gradle user cache. `gradle/libbox.properties` fixes its source revision,
immutable artifact URL, byte size, and SHA-256. Every build verifies the hash
and required native ABIs before compilation. To fetch it explicitly:

```bash
make fetch-libbox
```

Debug APK:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Install on a connected device:

```bash
make install
```

## Debug Logs

The app writes sanitized runtime logs to the in-app Logs screen and Android
logcat:

```bash
adb logcat -s ProxySwitcherVPN
```

Logs include route selection, proxy tests, upstream monitor results, reconnect
attempts, backoff, TUN setup, engine lifecycle, and final fail-closed reasons.
Proxy passwords are masked.

## Release

The version is read from `VERSION`.

```bash
make update-version
make release
```

`make release` updates Gradle `versionCode`/`versionName`, runs checks, builds
the release, creates a commit/tag, and pushes the tag.

A signed release requires `keystore.properties`. Do not commit secrets or the
keystore.

## License

Proxy Switcher VPN is licensed under
[GNU GPL v3 or later](../LICENSE). Releases embed sing-box/libbox, so distributors
must also preserve third-party notices and provide the exact corresponding
source required by GPLv3. See [third-party notices](THIRD_PARTY_NOTICES.md) and
the [dependency license audit](legal/dependency-license-audit.md).
