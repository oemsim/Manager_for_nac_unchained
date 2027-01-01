# Credits & Open-Source Attribution

All core head-unit patches, scripts, and root tooling belong to their respective authors and community contributors. **Manager for nac_unchained (Omelnyk55)** is only an independent Android front-end that runs the official scripts verbatim.

---

## Upstream Projects & Community

| Author / Group | Contribution | Link |
| :--- | :--- | :--- |
| **Omelnyk55** | Full `nac_unchained` module suite (`01`–`10`), `_framework`, official `install-all.sh`, `uninstall-all.sh`, and `check-clean.sh` scripts | [github.com/Omelnyk55/nac_unchained](https://github.com/Omelnyk55/nac_unchained) |
| **ludwig-v** | `open-my-nac` — ESP32-S3 based root & SSH access tool for NAC Wave 4 | [github.com/ludwig-v/open-my-nac](https://github.com/ludwig-v/open-my-nac) |
| **Stellantis / PSA Community** | Real-world testing and verification across Peugeot 3008/5008, 508, 2008, Citroën C5 Aircross (including live `v2.2-rc.1-b35` verification on a 2024 model), and Opel Corsa F | — |

---

## Upstream License Summary

- **`nac_unchained` (Omelnyk55):** Licensed under [**PolyForm Noncommercial 1.0.0**](https://github.com/Omelnyk55/nac_unchained/blob/main/LICENSE).
  - Free for personal use, research, and hobby purposes.
  - **Commercial use, resale, or paid installation is strictly prohibited.**
- Factory system files modified during patching remain the property of **PSA / Stellantis** and their respective rights holders.

---

## Open-Source Android Libraries

This app is built with the following libraries (see `gradle/libs.versions.toml` for exact versions):

- **AndroidX & Jetpack Compose** — `activity-compose`, `core-ktx`, `lifecycle-runtime-ktx`, `lifecycle-runtime-compose`, `lifecycle-viewmodel-compose`, `navigation-compose`, `compose-bom`, `material3`, `material-icons-core`, `material-icons-extended`
- **Persistence** — `androidx.room` (`room-runtime`, `room-ktx`, `room-compiler`), `androidx.datastore:datastore-preferences`
- **Coroutines** — `kotlinx-coroutines-core`, `kotlinx-coroutines-android`
- **Networking & Serialization** — `Retrofit`, `OkHttp`, `logging-interceptor`, `Moshi` (`moshi-kotlin`, `moshi-kotlin-codegen`, `converter-moshi`)
- **Images** — `Coil` (`coil-compose`)
- **SSH & Cryptography** — [`mwiede/jsch`](https://github.com/mwiede/jsch), `Bouncy Castle` (`bcprov-jdk18on`)
- **Testing** — `JUnit`, `Robolectric`, `kotlinx-coroutines-test`, `androidx.compose.ui:ui-test-junit4`
