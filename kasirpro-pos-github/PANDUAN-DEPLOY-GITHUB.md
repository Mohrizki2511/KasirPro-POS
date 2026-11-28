# Panduan Deploy KasirPro POS lewat GitHub

Hasilnya: setiap kali kamu push kode ke GitHub, APK otomatis dibuild oleh GitHub Actions dan bisa langsung didownload. Tidak perlu Android Studio.

## Bagian A. Upload project ke GitHub

1. Buat akun di https://github.com kalau belum punya.
2. Klik **+** (kanan atas) > **New repository**.
   - Repository name: `kasirpro-pos`
   - Pilih **Private** (disarankan, karena ini aplikasi bisnis)
   - Jangan centang "Add a README" atau opsi lain
   - Klik **Create repository**
3. Ekstrak zip ini di komputer, lalu pilih salah satu cara:

**Cara 1: lewat web (paling mudah, tanpa install apa pun)**
- Di halaman repo kosong, klik **uploading an existing file**.
- Drag seluruh ISI folder (folder `app`, `backend`, `gradle`, `public`, `.github`, dan file-file di root) ke halaman.
- Penting: folder `.github` bersifat tersembunyi. Pastikan ikut ter-upload. Kalau tidak muncul, aktifkan "Show hidden files" di komputer kamu.
- Isi pesan commit, klik **Commit changes**.
- Catatan: upload via web dibatasi 100 file per sekali upload. Project ini punya 130+ file, jadi upload dalam 2 sampai 3 kali (misalnya `public` dulu, lalu sisanya).

**Cara 2: lewat Git (disarankan, tidak ada batas file)**
```bash
cd kasirpro-pos
git init
git add .
git commit -m "Commit pertama KasirPro POS"
git branch -M main
git remote add origin https://github.com/USERNAME_KAMU/kasirpro-pos.git
git push -u origin main
```
Ganti `USERNAME_KAMU` dengan username GitHub kamu. Saat diminta password, pakai Personal Access Token (GitHub > Settings > Developer settings > Personal access tokens).

## Bagian B. Build APK otomatis (debug)

1. Setelah push, buka repo di GitHub, klik tab **Actions**.
2. Workflow **Build APK KasirPro** akan berjalan sendiri (sekitar 5 sampai 10 menit untuk build pertama).
3. Kalau sudah ada centang hijau, klik run tersebut, scroll ke bawah ke bagian **Artifacts**, lalu download **KasirPro-debug-apk**.
4. Ekstrak zip-nya, kirim file `.apk` ke HP, lalu install (izinkan "Install dari sumber tidak dikenal").

Kamu juga bisa menjalankan manual: tab **Actions** > **Build APK KasirPro** > **Run workflow**.

APK debug cocok untuk uji coba. Untuk dibagikan ke kasir atau pelanggan, pakai APK release (Bagian C).

## Bagian C. APK Release bertanda tangan (untuk dibagikan)

### C1. Buat keystore (sekali saja)
Butuh JDK terpasang. Jalankan di terminal:
```bash
keytool -genkeypair -v -keystore my-upload-key.jks -alias upload \
  -keyalg RSA -keysize 2048 -validity 10000
```
- Alias **harus** `upload` (sudah ditentukan di `build.gradle.kts`).
- Catat password keystore dan password key.
- **Simpan file `my-upload-key.jks` di tempat aman dan buat cadangan.** Kalau hilang, kamu tidak bisa merilis update dengan tanda tangan yang sama. File ini jangan pernah di-upload ke GitHub (sudah dicegah oleh `.gitignore`).

### C2. Ubah keystore jadi teks base64
- Linux/Mac: `base64 -w 0 my-upload-key.jks` (Mac: `base64 -i my-upload-key.jks`)
- Windows PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("my-upload-key.jks"))`

Salin seluruh hasilnya.

### C3. Simpan di GitHub Secrets
Repo > **Settings** > **Secrets and variables** > **Actions** > **New repository secret**. Buat 3 secret:

| Nama | Isi |
|---|---|
| `KEYSTORE_BASE64` | Hasil base64 dari langkah C2 |
| `STORE_PASSWORD` | Password keystore |
| `KEY_PASSWORD` | Password key |

### C4. Rilis dengan membuat tag
```bash
git tag v1.0.0
git push origin v1.0.0
```
Atau lewat web: repo > **Releases** > **Draft a new release** > buat tag baru `v1.0.0` > **Publish**.

Workflow akan build APK release, lalu menaruhnya di halaman **Releases** repo. Dari sana APK bisa didownload langsung (di repo private, hanya kamu dan kolaborator yang bisa mengunduh).

Untuk versi berikutnya, naikkan `versionCode` dan `versionName` di `app/build.gradle.kts`, lalu buat tag baru (`v1.0.1`, dan seterusnya).

## Bagian D. Setelah APK terpasang

1. Deploy backend Google Apps Script dari folder `backend/` (`setup.gs` dan `code.gs`) sebagai Web App.
2. Buka aplikasi di HP > menu **Konfigurasi**, lalu tempel URL Web App yang berakhiran `/exec`.

URL ini diisi langsung di dalam aplikasi, jadi tidak perlu mengubah kode dan build ulang.

## Troubleshooting

| Masalah | Solusi |
|---|---|
| Tab Actions kosong | Folder `.github/workflows/` belum ikut ter-upload. Upload ulang. |
| Build gagal: `Gradle ... not found` | Pastikan `gradle-version` di workflow sama dengan `gradle/wrapper/gradle-wrapper.properties` (9.3.1). |
| Build release gagal soal keystore | Cek 3 secret sudah benar, nama persis sama, dan alias keystore `upload`. |
| APK tidak bisa diinstal | Izinkan install dari sumber tidak dikenal. Jangan campur APK debug dan release dalam satu HP, uninstall dulu salah satunya. |
| Build gagal karena versi dependency | Buka log di tab Actions, salin pesan error pertama, lalu kirim ke saya. |
