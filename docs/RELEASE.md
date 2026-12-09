# Runbook Rilis

Panduan langkah-demi-langkah bagi maintainer: dari persiapan, penandaan tag, sampai rilis otomatis via GitHub Actions dan verifikasi hasilnya. Seluruh build dilakukan di CI — jangan memproduksi APK/AAB dari mesin lokal.

## 1. Pra-rilis

1. Pastikan branch `main` hijau (workflow CI lulus tanpa gagal).
2. Buka `app/build.gradle.kts`, naikkan `versionCode` dan `versionName` (contoh: `1` / `1.0.0` → `2` / `1.0.1`).
3. Tulis ringkasan perubahan untuk pesan tag (akan menjadi release notes).
4. Commit ke `main` dan push.

## 2. Membuat tag

Gunakan tag **annotated** — pesannya dipakai sebagai release notes:

```bash
git tag -a v1.0.1 -m "Rilis 1.0.1

- Perbaikan klaim faucet
- Perbaikan UI tema gelap"
git push origin v1.0.1
```

Format: `v` + versi (contoh `v1.0.1`). Tag `v*` memicu workflow `release.yml` secara otomatis.

## 3. Apa yang dilakukan Actions

Workflow `release.yml` pada tag `v*`:

1. **Job `validate`** — unit test (`testDebugUnitTest`), `assembleRelease`, dan `bundleRelease`, lalu menulis `release-notes.md` dari isi tag (`git tag -l --format='%(contents)'`) atau commit terakhir (`git log -1 --pretty=%B`). Artefak APK unsigned, AAB, dan release notes diunggah.
2. **Job `sign-and-release`** — mengunduh artefak ke `dist/`, menginstal build-tools 34.0.0, lalu:
   - **Jika secret `KEYSTORE_BASE64` tersedia:** `zipalign` → `apksigner sign` → `apksigner verify --print-certs` → APK `FLOP-GO-<tag>-signed.apk` dipublish.
   - **Jika secret kosong:** APK unsigned `FLOP-GO-<tag>-unsigned.apk` dipublish.
3. **GitHub Release** dibuat (softprops/action-gh-release@v2) berisi APK signed (atau unsigned), AAB, dan release notes.

Pantau di tab Actions; durasi tipikal tiap job 5–15 menit (timeout 30 menit).

## 4. Verifikasi pasca-rilis

1. Buka halaman Releases — pastikan ada APK (signed atau unsigned), AAB, dan release notes.
2. Verifikasi tanda tangan APK signed (dengan build-tools lokal):

   ```bash
   apksigner verify --print-certs FLOP-GO-v1.0.1-signed.apk
   ```

   Cocokkan sertifikat (SHA-256) dengan keystore yang dipakai di CI.
3. Untuk APK unsigned (secrets belum diatur), sifatnya hanya verifikasi build, **bukan untuk dipasang**.
4. Umpan balik cepat terhadap bug: buka issue dengan label `release`.

## 5. Troubleshooting

| Gejala | Kemungkinan penyebab | Solusi |
| --- | --- | --- |
| Job `sign-and-release` gagal di `download-artifact` — "artifact name beda" / `dist/` kosong | Nama artifact di-upload tidak sama dengan yang diunduh, atau job `validate` gagal sehingga tidak ada yang diunggah | Cek log `validate`; pastikan `needs: validate` dan pastikan langkah unduh memakai `path: dist`; nama artifact di `release.yml` (release-apk / release-aab / release-notes) harus sama persis antara `upload-artifact` dan `download-artifact` |
| Langkah `sign` dilewati atau APK rilis "unsigned" padahal ingin signed | Secret `KEYSTORE_BASE64` (atau `KEYSTORE_PASSWORD` / `KEY_ALIAS` / `KEY_PASSWORD`) belum diisi atau salah | Isi 4 secrets di Settings → Secrets and variables → Actions; lihat panduan signing di README |
| `apksigner sign` gagal: "keystore was tampered with, or password was incorrect" | `KEYSTORE_BASE64` rusak (mis. `base64` dibuat dengan `w= 0` di macOS menghasilkan newline) atau password salah | Ulangi `base64 -w 0` (atau `base64 -b 0` di macOS) dan pastikan password/alias cocok dengan `keytool -list -v -keystore keystore.jks` |
| `zipalign` / `apksigner` "command not found" | Build-tools 34.0.0 belum terpasang di runner | Pastikan langkah `sdkmanager "build-tools;34.0.0"` berjalan sukses sebelum langkah sign |
| Test Robolectric gagal sesekali ("flaky") — java.net / timeout saat unduh Robolectric jars | Beban jaringan runner atau keterbatasan sumber daya Robolectric | Re-run job (Re-run failed jobs); jika berulang, jalankan ulang di laptop lokal tidak disarankan — cukup re-run CI dan catat di issue |
| APK tidak muncul di release; job hijau tapi assets kosong | `fail_on_unmatched_files: true` menolak file yang tidak cocok dengan `files:` | Pastikan nama file persis (signed vs unsigned variant); periksa log langkah "Create GitHub Release" |
| `versionCode` di APK rilis tidak naik | Lupa menaikkan `versionCode` di `app/build.gradle.kts` sebelum menandai | Naikkan `versionCode`, commit ke `main`, hapus dan buat ulang tag, atau tandai versi baru |
| Cron nightly tidak berjalan | Guard `if: github.repository == 'SecretArrow/FLOP-GO'` menghalangi (fork), atau fork/pembatalan GitHub menonaktifkan schedule | Pastikan repo benar; cek juga `Actions` → `Nightly` → `Enable workflow`; di fork, jalankan via `workflow_dispatch` |
| `lint` gagal namun build sukses | Peringatan lint baru yang melebihi baseline | Lihat laporan lint (artifact `lint-report` dari job yang gagal); perbaiki sumber di PR berikutnya |

## 6. Referensi Cepat Secrets

| Secret | Wajib untuk APK signed? | Keterangan |
| --- | --- | --- |
| `KEYSTORE_BASE64` | Ya | Keystore binary yang di-encode base64 |
| `KEYSTORE_PASSWORD` | Ya | Password keystore |
| `KEY_ALIAS` | Ya | Alias kunci (mis. `flopgo`) |
| `KEY_PASSWORD` | Ya | Password private key |
