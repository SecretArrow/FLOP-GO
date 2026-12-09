# Kebijakan Keamanan

## Melaporkan Kerentanan

Kirimkan laporan melalui salah satu kanal berikut:

- **Aplikasi FLOP GO** — buat **GitHub Security Advisory** privat di repo ini: tab Security → "Report a vulnerability". Jangan buka issue publik untuk kerentanan.
- **Jaringan FLOP** (testnet, kontrak, infrastruktur chain) — email ke <security@flop.finance>.

Sertakan: langkah reproduksi, versi aplikasi (lihat Settings → About di aplikasi), dampak yang diperkirakan, dan CVE/CWE bila ada. Harap beri waktu hingga 90 hari sebelum publikasi.

## Scope

**Dalam scope (aplikasi):**

- Penanganan seed/mnemonic: enkripsi Android Keystore, kebocoran ke log, backup, atau jaringan.
- Kelemahan kripto ed25519 / Tink / AES-GCM pada jalur penyimpanan seed.
- Kebocoran data lewat backup (`allowBackup`, `dataExtractionRules`) atau notifikasi.
- Kelemahan komunikasi jaringan ke faucet / FLOPScan.

**Di luar scope:**

- Kerentanan jaringan FLOP — laporkan ke <security@flop.finance>.
- Bruteforce terhadap perangkat yang sudah terkunci...
- Alat farming otomatis / multi-akun yang menyalahi aturan keadilan testnet.
- Issue fungsional biasa (UI, crash) — gunakan issue publik.

## Kebijakan Data

- **Seed tidak pernah masuk log**: tidak ada `Log.d`/`Log.e` yang mencetak seed, mnemonic, atau kunci privat...
- **Seed tidak pernah keluar dari device**: tidak ada analytics, telemetry, atau crash reporter.
- **Tidak ada backup seed**: `allowBackup=false` dan `dataExtractionRules` mengecualikan seed dari backup ADB dan transfer perangkat.
- **Notifikasi opsional** dan tidak memuat data sensitif.
