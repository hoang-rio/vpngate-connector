# Approved OSS / Third-Party Component List

Baseline policy for VPN Gate Connector (this repository). This is a project working record, not legal advice.

## Project context

- **Project license:** GPL-3.0 (see `LICENSE`).
- **Distribution:** Android app released on Google Play (free/pro flavors). GPL redistribution obligations apply (Corresponding Source for the exact released version).
- **Source of truth for notices:** `THIRD_PARTY_NOTICES.md` (and submodule LICENSE/NOTICE files).

## Policy categories

| Category | Meaning | Examples / notes |
|---|---|---|
| **Approved** | Permissive licenses generally compatible with GPLv3 distribution; keep copyright/license notices. | MIT, Apache-2.0, BSD-2-Clause, BSD-3-Clause, ISC, Bouncy Castle (MIT-style), CC0/Unlicense (verify). |
| **Approved with obligations** | Usable, but must satisfy specific obligations (copyleft/notice/source/attribution). | GPL-2.0-or-later, GPL-3.0, LGPL (dynamic/linking rules), MPL-2.0 (file-level copyleft). Keep upstream notices/exceptions. |
| **Review required** | License compatibility/obligations unclear or potentially conflicting; get maintainer/legal review before adding/releasing. | GPL-2.0-only (incompatible with GPLv3-only combination), LGPL static-linking cases, custom licenses, dual-license selections, unknown licenses. |
| **Terms/Restricted** | Not OSI-open-source or governed by proprietary/commercial/platform terms; verify redistribution/data/privacy terms before release. | Google Play services / Firebase service terms, Google Mobile Ads SDK, Play Billing, UMP, Play Core, Start.io SDK, other commercial SDKs. |
| **Prohibited (without explicit approval)** | Strong network-copyleft/proprietary-incompatible restrictions or unapproved commercial terms. | AGPL-3.0, SSPL, Commons Clause-addons, unlicensed/unknown code, SDKs with redistribution restrictions incompatible with project. |

## Current component decisions (baseline)

| Component | Version / ref | License / terms | Category | Notes |
|---|---|---|---|---|
| VPN Gate Connector (this repo) | master / release tags | GPL-3.0 | Approved with obligations | Provide Corresponding Source for shipped releases (`f*`/`p*` tags). |
| ics-openvpn code in `vpnLib` (modified) | upstream v0.7.69 base | Upstream GPL-2.0-or-later with OpenSSL/Apache linking exceptions; module distributed as GPL-3.0 | Approved with obligations | Preserve upstream notice: `vpnLib/doc/ICS-OPENVPN-LICENSE.txt`. Keep GPL notices in source. |
| Open SSTP Client (`sstpClient`) | submodule `2a3b7db` | MIT | Approved | Keep `sstpClient/LICENSE`. |
| SoftEther-Android-Module (`SoftEtherClient`) | submodule | GPLv3 | Approved with obligations | Original module code under GPLv3; keep `SoftEtherClient/LICENSE` and `THIRD_PARTY_NOTICES.md`; third-party components (OpenSSL, SoftEtherVPN reference) remain under their own licenses. |
| SoftEtherVPN_Stable reference (external, not bundled) | v4.44-9807-rtm | Apache-2.0 | Approved | Reference only; no submodule/binary distribution in app. |
| OpenSSL (bundled static libs) | 3.6.5 | Apache-2.0 | Approved with obligations | Bundled binaries: `SoftEtherClient/src/main/jniLibs/<abi>/lib{ssl,crypto}.a`. Keep `openssl/LICENSE.txt` + build provenance; no upstream NOTICE.txt for 3.6.5. |
| Bouncy Castle (`bcprov-jdk15on`/`jdk18on`) | removed | MIT-style (Bouncy Castle Licence) | Removed | Dependency was declared in SoftEtherClient but no Java/Kotlin usage was found; removed after compile verification. |
| Glide | 5.0.9 (declared) | BSD/Apache-2.0-style (Glide license) | Approved | Verify exact license/notice on version bumps. |
| Gson / Guava / Retrofit / OkHttp / Okio | as resolved | Apache-2.0 | Approved | Standard JVM/Android deps. |
| AndroidX / Jetpack / Material / Kotlin / kotlinx | as resolved | Apache-2.0 (mostly) | Approved | Verify any non-Apache exception on add/update. |
| MPAndroidChart | v3.1.0 | Apache-2.0 | Approved |  |
| Sharp / Shimmer / jspecify / javax.inject | as resolved | Apache-2.0 / BSD-2-Clause / Apache-2.0 | Approved | Verify on update. |
| Google Play services / GMS | as resolved | Google proprietary SDK terms | Terms/Restricted | Not OSI OSS; comply with Google terms/privacy disclosures. |
| Firebase SDK components | BOM 34.19.0 / as resolved | Apache-2.0 source license for many components; Firebase/Google service terms apply | Approved with obligations / Terms | Keep notices; review service terms for enabled Firebase services. |
| Google Mobile Ads SDK (`ads-mobile-sdk`) | 1.5.0 | Google proprietary SDK terms | Terms/Restricted | Ads/privacy disclosures required. |
| Play Billing (`billing-ktx`) | 9.1.0 | Google Play Billing terms | Terms/Restricted |  |
| Play App Update / Play Core | 2.1.0 / as resolved | Play Core SDK terms | Terms/Restricted |  |
| User Messaging Platform (UMP) | 3.2.0 (pinned) | Google proprietary SDK terms | Terms/Restricted | Keep pinned/audited. |
| Start.io (`io.start:admob-mediation`, transitive StartApp SDK) | declared `3.+` (resolved 3.0.1 at audit time) | Commercial/partner SDK terms (not OSI OSS) | Terms/Restricted | **Action:** pin exact version; verify data/redistribution terms before release. |
| Chromium Cronet / protobuf-javalite (transitive) | as resolved | BSD-3-Clause (verify exact versions) | Approved (verify) | Confirm notices when shipped. |

## Release checklist (OSS/compliance)

- [ ] Resolve dependencies for the exact release tag/commit (`freeReleaseRuntimeClasspath` / `proReleaseRuntimeClasspath`).
- [ ] Update `THIRD_PARTY_NOTICES.md` and in-app license screen for any added/changed shipped component.
- [ ] Confirm no new component is `Review required` / `Prohibited` / unknown.
- [ ] Pin wildcard versions before release (e.g. `io.start:admob-mediation`).
- [ ] For GPL components, ensure Corresponding Source is available for the exact shipped version (public tag + source instructions).
- [ ] For bundled binaries (OpenSSL), keep license + provenance and reproducible build reference.
- [ ] Record audit date and baseline tag/commit.

## Change log

- 2026-12-15: Initial baseline created on `master` (post OSS-compliance merge). Based on Gradle-resolved runtime classpath + bundled component review.
