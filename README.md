# VPN Gate Connector
[![Android CI](https://github.com/hoang-rio/vpngate-connector/actions/workflows/android-ci.yml/badge.svg)](https://github.com/hoang-rio/vpngate-connector/actions/workflows/android-ci.yml)

## A VPN Gate Client for android

Supports multiple VPN protocols — **SoftEther VPN** (native implementation, no third-party client required), **OpenVPN**, **MS-SSTP**, and **L2TP/IPsec** (Android 12 and below only) — across both free and paid VPN Gate servers.

**Available in Google Play Store**

<img src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" style="width: 300px;">


Free Version: https://play.google.com/store/apps/details?id=vn.unlimit.vpngate

Pro Version: https://play.google.com/store/apps/details?id=vn.unlimit.vpngatepro

# Protocol Support

| Protocol | Transport | Free Server | Paid Server |
|----------|-----------|:-----------:|:-----------:|
| SoftEther VPN | TCP | ✅ | ✅ |
| SoftEther VPN | UDP | ✅ | ✅ |
| OpenVPN | TCP | ✅ | ✅ |
| OpenVPN | UDP | ✅ | ✅ |
| MS-SSTP | TCP | ✅ | ✅ |
| L2TP/IPsec | — | ✅ ⚠️ | ✅ ⚠️ |

### SoftEther VPN
Native SoftEther VPN protocol implementation via the [SoftEther-Android-Module](https://github.com/hoang-rio/SoftEther-Android-Module) submodule (no third-party VPN client required).

Supports TCP and UDP (RUDP V1 + V2) transports. V2 uses ChaCha20-Poly1305 AEAD with automatic fallback to V1 on servers that don't support it.

**Authentication methods:**

| Method | Free Server | Paid Server |
|--------|:-----------:|:-----------:|
| Anonymous | ✅ | — |
| Hashed Password | ✅ | — |
| Plain Password (RADIUS) | — | ✅ |

- Free servers authenticate as `vpn`/`vpn` against the `vpngate` virtual hub
- Paid servers authenticate with user credentials against the `VPNGatePaid` virtual hub via RADIUS

### OpenVPN
Powered by [OpenVPN for Android](https://github.com/schwabe/ics-openvpn). Supports TCP and UDP transports with automatic or user-selected protocol.

### MS-SSTP
Powered by [Open SSTP Client](https://github.com/kittoku/Open-SSTP-Client). Connects over HTTPS/TLS using the standard Microsoft SSTP protocol with username/password authentication.

### L2TP/IPsec
Uses the Android OS built-in L2TP/IPsec client. Available on both free and paid servers.

> ⚠️ **Deprecated by Android**: Google deprecated the built-in L2TP/IPsec VPN in **Android 12** (API 31) and fully removed it in **Android 13** (API 33). This protocol only works on devices running **Android 12 or below**. For Android 13+, please use SoftEther VPN, OpenVPN, or MS-SSTP instead.

# Source code (Corresponding Source)

This repository is the public source for the VPN Gate Connector app releases distributed on Google Play.

- Free flavor (`vn.unlimit.vpngate`): tag `f<versionName>` (latest: `f2.4.0`, versionCode 143)
- Pro flavor (`vn.unlimit.vpngatepro`): tag `p<versionName>` (latest: `p2.3.1`, versionCode 132)

To obtain the exact source for a released version (including submodules):

```bash
git clone --recurse-submodules https://github.com/hoang-rio/vpngate-connector.git
cd vpngate-connector
git checkout f2.4.0   # or p2.3.1 / the tag matching the installed version
git submodule update --init --recursive
```

Release tags are published in this repository; the checked-out tag corresponds to the Play release with the same version.

# LICENSE

This project is under GPLv3 LICENSE. If you redistribute this project or a derivative work, you must comply with GPLv3 (including providing the Corresponding Source).

This project uses third-party components. Key components include:
* [**OpenVPN for Android (ics-openvpn)**](https://github.com/schwabe/ics-openvpn) (vpnLib, modified) — distributed under GPLv3; based on upstream ics-openvpn v0.7.69 (GPLv2-or-later) and retains upstream copyright/linking-exception notices. See [vpnLib/LICENSE](https://github.com/hoang-rio/vpnLib/blob/main/LICENSE), [vpnLib/doc/ICS-OPENVPN-LICENSE.txt](https://github.com/hoang-rio/vpnLib/blob/main/doc/ICS-OPENVPN-LICENSE.txt), and [vpnLib/README.md](https://github.com/hoang-rio/vpnLib/blob/main/README.md).
* [**Open SSTP Client for Android**](https://github.com/kittoku/Open-SSTP-Client) (sstpClient submodule) — MIT License. See [sstpClient/LICENSE](https://github.com/hoang-rio/Open-SSTP-Client/blob/vpngate-connector/LICENSE).
* [**SoftEther-Android-Module**](https://github.com/hoang-rio/SoftEther-Android-Module) (SoftEtherClient submodule) — GPLv3 for original code; references SoftEtherVPN (Apache-2.0) as external protocol reference and includes OpenSSL 3.6.5 (Apache-2.0) binaries. See [SoftEtherClient/LICENSE](https://github.com/hoang-rio/SoftEther-Android-Module/blob/main/LICENSE), [SoftEtherClient/README.md](https://github.com/hoang-rio/SoftEther-Android-Module/blob/main/README.md), and [SoftEtherClient/THIRD_PARTY_NOTICES.md](https://github.com/hoang-rio/SoftEther-Android-Module/blob/main/THIRD_PARTY_NOTICES.md).
* [**glide**](https://github.com/bumptech/glide) — Apache License, Version 2.0.

Other third-party dependencies (AndroidX/Google/Firebase/Play services, Gson, Guava, Retrofit, MPAndroidChart, etc.) are declared in Gradle manifests and retain their respective licenses/terms.

Made with ♥ and a lot of coffee by [hoangrio](https://github.com/hoang-rio)