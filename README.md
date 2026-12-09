# FLOP GO

> Companion Android native untuk farming airdrop FLOP testnet.

[![CI](https://github.com/SecretArrow/FLOP-GO/actions/workflows/ci.yml/badge.svg)](https://github.com/SecretArrow/FLOP-GO/actions/workflows/ci.yml)
[![Release](https://github.com/SecretArrow/FLOP-GO/actions/workflows/release.yml/badge.svg)](https://github.com/SecretArrow/FLOP-GO/actions/workflows/release.yml)

FLOP GO membantu peserta testnet FLOP menjaga streak farming harian: checklist tugas, klaim faucet, pantau saldo dan voucher, semuanya dari satu aplikasi Android native — tanpa membuka browser. Seluruh proses build, test, dan rilis berjalan di GitHub Actions, sehingga siapa pun dapat memverifikasi artefak dari sumber.

> ⚠️ **Disclaimer:** test-FLOP **tidak memiliki nilai pasar** dan tidak dijamin dikonversi ke token apa pun di masa depan. FLOP GO adalah alat bantu riset testnet, bukan produk investasi, dan **bukan afiliasi resmi Flop Labs**. Patuhi aturan keadilan testnet (satu akun per orang, dilarang multi-akun / VPN abuse / bot otomatis / farming penuh sewa). Gunakan hanya seed testnet, dan hanya di jaringan testnet.

## Fitur

- **Checklist harian + streak** — tugas farming tiap hari, tercatat di device, dengan streak tracker.
- **Klaim faucet in-app** — klaim langsung dari aplikasi; seed ed25519 terenkripsi dengan Android Keystore (AES-GCM), tidak pernah keluar dari device.
- **Monitor voucher & saldo** — nilai tukar voucher serta saldo rekening via API FLOPScan.
- **Countdown kampanye voucher** — hitung mundur berakhirnya kampanye, agar tidak ada hari yang terlewat.
- **Tema gelap-neon / terang / otomatis** — mengikuti sistem atau dipilih manual.
- **Pengingat harian + notifikasi** — WorkManager menjadwalkan pengingat, notifikasi sepenuhnya opsional.

## Teknologi

| Komponen | Versi / Pustaka |
| --- | --- |
| Bahasa | Kotlin 2.0.21 |
| UI | Jetpack Compose (BOM 2024.12.01) + Material 3 |
| Build | AGP 8.7.3 · Gradle 8.10.2 (wrapper) |
| Jaringan | Retrofit 2.11.0 + kotlinx-serialization · OkHttp 4.12.0 |
| Kripto | Tink 1.15.0 (ed25519) |
| Background | WorkManager |
| Persistensi | DataStore (Preferences) |
| Test | Robolectric 4.14.1 + JUnit 4 + kotlin-test + Turbine |

## Arsitektur

Arsitektur MVVM satu-modul: UI Compose → ViewModel (state `StateFlow`) → Repository → sumber data lokal (DataStore) atau remote (Retrofit). Kripto ed25519 dijalankan murni di Kotlin (BIP39, Blake2b, ed25519) dengan kunci disegel Android Keystore. Beberapa `SyncWorker` / `DailyReminderWorker` menjaga penyegaran data dan pengingat harian.

```
app/src/main/java/network/flop/go/app/
├── crypto/        # BIP39, Blake2b, ed25519, Base58, SubstrateCrypto
├── data/
│   ├── local/     # ChecklistStore, WalletStore (DataStore)
│   ├── remote/    # FlopApi, FaucetClient (Retrofit)
│   └── Models.kt, FlopRepository.kt
├── notify/        # Notifier (notifikasi opsional)
├── ui/            # Compose UI + ViewModel
│   └── settings/  # SettingsStore (tema, preferensi)
├── work/          # SyncWorker, DailyReminderWorker (WorkManager)
└── FlopApplication.kt
```

## Kebijakan Build — GitHub Actions Only

**Semua build, test, dan rilis dilakukan via GitHub Actions; tidak ada build lokal.** Tidak ada binary yang diproduksi di luar CI, sehingga APK/AAB pada halaman Releases selalu dapat direkonstruksi dari sumber yang terlihat.

| Workflow | Pemicu | Isi |
| --- | --- | --- |
| [ci.yml](.github/workflows/ci.yml) | `push` / `pull_request` ke `main` | `lint` + `testDebugUnitTest`, lalu `assembleDebug`; APK debug diunggah sebagai artifact |
| [nightly.yml](.github/workflows/nightly.yml) | `schedule` 03:17 UTC + manual | `lint` + `testDebugUnitTest` + `assembleDebug`; laporan diunggah saat gagal |
| [release.yml](.github/workflows/release.yml) | tag `v*` | `testDebugUnitTest` + `assembleRelease` + `bundleRelease`, lalu sign via `apksigner` + GitHub Release |

## Menyiapkan Signing (maintainer)

APK rilis ditandatangani di CI dengan `apksigner`, bukan oleh Gradle. Simpan 4 secrets di repo (Settings → Secrets and variables → Actions):

| Secret | Isi |
| --- | --- |
| `KEYSTORE_BASE64` | file keystore hasil `base64` |
| `KEYSTORE_PASSWORD` | password keystore |
| `KEY_ALIAS` | alias kunci di dalam keystore |
| `KEY_PASSWORD` | password private key |

Contoh pembuatan keystore dan encoding base64:

```bash
# 1. Buat keystore (validitas ~30 tahun)
keytool -genkeypair -v \
  -keystore keystore.jks -alias flopgo \
  -keyalg RSA -keysize 2048 -validity 10950

# 2. Encode ke base64 untuk GitHub Secrets
base64 -w 0 keystore.jks > keystore.b64
```

Jika `KEYSTORE_BASE64` tidak diisi, workflow rilis tetap berjalan dan mempublish APK **unsigned** (`FLOP-GO-v…-unsigned.apk`) — berguna untuk verifikasi, bukan pemasangan.

## Proses Rilis

1. Naikkan `versionCode` / `versionName` di `app/build.gradle.kts`.
2. Commit ke `main`, lalu buat tag annotated: `git tag -a v1.0.1 -m "Rilis 1.0.1"` → push tag.
3. Workflow `release.yml` otomatis: test → build APK/AAB → sign → buat GitHub Release dengan release notes dari pesan tag.
4. Verifikasi tanda tangan: `apksigner verify --print-certs FLOP-GO-v1.0.1-signed.apk`.

Runbook lengkap: [docs/RELEASE.md](docs/RELEASE.md).

## Keamanan

- Seed ed25519 disimpan terenkripsi **Android Keystore AES-GCM** di device, dan **tidak pernah keluar dari device**.
- Tidak ada analytics, telemetry, atau pelacakan pihak ketiga.
- Notifikasi pengingat sepenuhnya opsional.
- `allowBackup=false` + `dataExtractionRules` mengecualikan data seed dari backup/cloud.

Lihat [docs/SECURITY.md](docs/SECURITY.md).

## Tautan Resmi FLOP

- X (Twitter): <https://x.com/flop_labs>
- Discord: <https://chat.flop.network>
- Faucet: <https://faucet.flop.network>
- FLOPScan (explorer testnet): <https://testnet.flopscan.io>
- Situs resmi: <https://flop.finance/official>
- Dokumentasi: <https://docs.flop.network>

## Lisensi

Distribusi di bawah [Apache License 2.0](LICENSE).

```
Copyright 2026 SecretArrow

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```
