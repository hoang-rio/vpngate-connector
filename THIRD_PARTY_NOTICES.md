# Third-Party Notices

This document lists third-party components used by VPN Gate Connector and information needed for compliance when redistributing the application.

This is a best-effort inventory based on manifests and bundled components in this repository. For a release, confirm the resolved (transitive) dependency set for the exact shipped tag.

## Project license

- **VPN Gate Connector** — GPLv3. See [LICENSE](LICENSE).

## Bundled / linked components (in-repo)

| Component | Where used | Version / reference | License | Source / notice |
|---|---|---|---|---|
| OpenVPN for Android (ics-openvpn) (modified in vpnLib) | `vpnLib/` (source-derived, project-modified module) | upstream v0.7.69 (`https://github.com/schwabe/ics-openvpn/tree/v0.7.69`) | GPLv3 for this module distribution; upstream ics-openvpn code was GPLv2-or-later with special linking exceptions (OpenSSL; Apache-2.0 libraries). Upstream notices preserved. | [vpnLib/LICENSE](https://github.com/hoang-rio/vpnLib/blob/main/LICENSE), [vpnLib/doc/ICS-OPENVPN-LICENSE.txt](https://github.com/hoang-rio/vpnLib/blob/main/doc/ICS-OPENVPN-LICENSE.txt) |
| Open SSTP Client for Android | `sstpClient/` (git submodule) | submodule `2a3b7db` (`git@github.com:hoang-rio/Open-SSTP-Client.git`, branch `vpngate-connector`) | MIT | [sstpClient/LICENSE](https://github.com/hoang-rio/Open-SSTP-Client/blob/vpngate-connector/LICENSE) |
| SoftEther-Android-Module (original module code) | `SoftEtherClient/` (git submodule) | submodule `7310cb8` (`git@github.com:hoang-rio/SoftEther-Android-Module.git`) | Apache-2.0 | [SoftEtherClient/LICENSE](https://github.com/hoang-rio/SoftEther-Android-Module/blob/main/LICENSE) |
| SoftEtherVPN_Stable (reference/embedded source) | `SoftEtherClient/SoftEtherVPN_Stable/` | v4.44-9807-rtm (per SoftEtherClient README) | Apache-2.0 | `SoftEtherClient/SoftEtherVPN_Stable/LICENSE` |
| OpenSSL | `SoftEtherClient` prebuilt static libs (`libssl.a`, `libcrypto.a`) linked into native module | **3.6.5** (`OPENSSL_VERSION_TEXT "OpenSSL 3.6.5 29 Sep 2026"`, see `SoftEtherClient/src/main/cpp/openssl/include/openssl/opensslv.h`) | Apache-2.0 | [SoftEtherClient/src/main/cpp/openssl/LICENSE.txt](https://github.com/hoang-rio/SoftEther-Android-Module/blob/main/src/main/cpp/openssl/LICENSE.txt); upstream source https://github.com/openssl/openssl (tag `openssl-3.6.5`). No upstream NOTICE.txt file is present for this version. |
| Bouncy Castle (`bcprov-jdk15on`) | `SoftEtherClient` Gradle dependency | 1.70 | Bouncy Castle Licence (MIT-style) | https://www.bouncycastle.org/licence.html |

### OpenSSL binary provenance (distribution note)

- Shipped/linked artifacts: prebuilt static libraries `libcrypto.a` and `libssl.a` for ABIs `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`.
- Canonical build input location used by `SoftEtherClient/src/main/cpp/CMakeLists.txt`: `SoftEtherClient/src/main/jniLibs/${ANDROID_ABI}/libssl.a` and `libcrypto.a` (headers from `SoftEtherClient/src/main/cpp/openssl/include`).
- Duplicate copies currently also exist in-repo under `SoftEtherClient/src/main/cpp/openssl-build/*/lib/` and `SoftEtherClient/src/main/cpp/openssl/` (cleanup recommended; keep one canonical copy to avoid version drift).
- Corresponding OpenSSL source is available from the upstream OpenSSL project (tag `openssl-3.6.5`). When redistributing binaries, retain the Apache-2.0 license text and this provenance note.

## Gradle-declared third-party dependencies (declared, not exhaustively verified here)

The following are declared in Gradle manifests; their licenses/terms must be confirmed from upstream metadata for the exact resolved versions used in a release. Most AndroidX/JetBrains/Google OSS libraries below are Apache-2.0; Google Play/Firebase/Ads components are governed by Google/partner terms.

### App (`app/build.gradle`)
- AndroidX: appcompat, core, browser, legacy-support-v4, navigation-fragment/ui-ktx, preference-ktx, room-runtime/compiler, lifecycle-extensions (Apache-2.0, declared by Google/AndroidX).
- Google / Firebase / Play: firebase-bom/messaging/config/analytics/crashlytics, play-app-update-ktx, billingclient, user-messaging-platform (Google terms / Apache-2.0 where stated).
- Ads: `com.google.android.libraries.ads.mobile.sdk:ads-mobile-sdk:1.5.0`, `io.start:admob-mediation` (Google/Start.io terms; verify before release).
- Networking/data/UI: Gson, Guava, Retrofit (+ converter-gson/scalars), MPAndroidChart, Glide, Sharp, Facebook Shimmer, Kotlin stdlib/coroutines (licenses per upstream; verify resolved versions).

### vpnLib (`vpnLib/build.gradle`)
- AndroidX appcompat/core-ktx/security-crypto (Apache-2.0, declared by Google/AndroidX).

### sstpClient (`sstpClient/build.gradle`)
- AndroidX preference-ktx/documentfile, Material Components, Kotlin stdlib, kotlinx-serialization-json (Apache-2.0, declared by upstream).

### SoftEtherClient (`SoftEtherClient/build.gradle`)
- androidx.core:core-ktx, Bouncy Castle `bcprov-jdk15on`, kotlinx-coroutines-android (see table above / upstream).

## Compliance actions still recommended

- Generate a resolved (transitive) OSS inventory/SBOM for the exact release tag and keep it with the release record.
- Confirm ics-openvpn upstream license text/exception applicability for the exact imported code revision (v0.7.69 basis) and retain it (done in `vpnLib/LICENSE`).
- Remove duplicate OpenSSL binary copies and record the exact build script/flags used to produce `libssl.a`/`libcrypto.a`.
- Ensure the in-app license screen and Play listing reference this notice / the repo tag for the shipped version.
- Pin wildcard dependency versions (e.g. `io.start:admob-mediation:3.+`) before release for reproducible compliance.
