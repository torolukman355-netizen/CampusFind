# CampusFind: Daftar Masalah, Kekurangan, dan Rencana Perbaikan

Hasil review kode CampusFind.zip (Java Swing, Maven, PostgreSQL, sekitar 26 ribu baris). Dokumen ini disusun sebagai checklist kerja: tiap temuan berisi lokasi, masalah, dampak, dan langkah perbaikan.

**Catatan:** review ini berdasarkan pembacaan kode. Aplikasi dan tes belum dijalankan, jadi verifikasi hasil perbaikan dengan `mvn test` setelah tiap langkah.

## 1. Ringkasan dan Urutan Pengerjaan

| Prioritas | ID | Masalah | Estimasi |
| --- | --- | --- | --- |
| Kritis | K1 | Login tanpa kata sandi yang membuat akun otomatis | 1 jam |
| Kritis | K2 | Mode demo login berdasarkan isi email | 1 jam |
| Kritis | K3 | Kredensial default dan akun seed lemah | 2 jam |
| Kritis | K4 | Deserialisasi Java dari file data | 3 jam |
| Tinggi | T1 | Kebijakan kata sandi, iterasi PBKDF2, tanpa rate limit | 3 jam |
| Tinggi | T2 | Upload bukti: validasi hanya di UI, ekstensi tidak diperiksa ulang | 2 jam |
| Tinggi | T3 | Klaim ganda saat banyak klien (hanya `synchronized`) | 3 jam |
| Tinggi | T4 | Fallback diam-diam ke file saat DB mati | 2 jam |
| Sedang | S1 | Query `findAll().stream()` tidak efisien | 2 jam |
| Sedang | S2 | Pengklaim dibuat ulang dari panjang NIM | 1 jam |
| Sedang | S3 | Ganti role dengan membuat objek baru | 2 jam |
| Sedang | S4 | QR code mudah ditebak | 3 jam |
| Sedang | S5 | Matching terlalu sederhana | 4 jam |
| Sedang | S6 | Kelas UI terlalu besar | 1 minggu |
| Rendah | R1 | Struktur Maven tidak standar | 2 jam |
| Rendah | R2 | Repositori kotor, skrip terikat ke satu komputer | 1 jam |
| Rendah | R3 | Tidak ada README, CI, analisis statis, cakupan tes | 4 jam |
| Rendah | R4 | Kode warisan dan duplikasi | 4 jam |
| Rendah | R5 | Fitur yang belum ada | bertahap |

**Urutan yang disarankan:** K1 sampai K4 dulu (keamanan), lalu T1 sampai T4, lalu R1 sampai R3 (supaya build bersih), baru S dan R4 sampai R5.

## 2. Masalah Kritis (Keamanan)

### K1. Login tanpa kata sandi yang membuat akun otomatis

- **Lokasi:** `service/AuthService.java`, method `login(String nomorIdentitas, String nama, Role role)` dan `login(String nomorIdentitas)`.
- **Masalah:** hanya memeriksa format NIM/NIP. Bila akun belum ada, method membuat akun baru lalu langsung membuat sesi. Role dipilih oleh pemanggil, termasuk `ADMIN`.
- **Dampak:** siapa pun yang bisa memanggil method ini masuk sebagai role apa pun. Saat ini UI memakai `loginWithEmail`, jadi belum terpakai, tetapi method masih `public`.
- **Perbaikan:**
  - Hapus kedua method itu, atau pindahkan ke kelas tes/dev yang tidak ikut build produksi.
  - Cari semua pemanggilnya (`grep -rn "authService.login("`), termasuk di tes, lalu ubah tes agar memakai `loginWithEmail` dengan akun seed.
- **Selesai bila:** tidak ada method autentikasi yang menerima role dari pemanggil, dan `mvn test` lulus.

### K2. Mode demo login berdasarkan isi email

- **Lokasi:** `AuthService.loginWithEmail`, blok setelah `if (userRepository != null)`.
- **Masalah:** bila repository `null`, email yang mengandung "admin" atau "petugas" mendapat role itu tanpa cek kata sandi.
- **Dampak:** bila suatu saat ada refactor yang membuat repository `null` (misal gagal inisialisasi), siapa pun menjadi admin.
- **Perbaikan:**
  - Wajibkan `userRepository` non-null di konstruktor (`Objects.requireNonNull`).
  - Hapus blok demo. Untuk tes, buat `InMemoryUserRepository` di folder `src/test`.
  - Hapus konstruktor `AuthService(AppSession)` yang meneruskan `null`.

### K3. Kredensial default dan akun seed lemah

- **Lokasi:** `DatabaseSeeder.seedUsers`, `DatabaseManager` (konstanta `DEFAULT_*`), `database.properties`, `docker-compose.yml`.
- **Masalah:**
  - Semua akun seed memakai `password123`, admin memakai `admin123`.
  - Password DB default `campusfind` tertanam di kode sebagai fallback.
  - `database.properties` ikut masuk zip.
- **Perbaikan:**
  1. Hapus `DEFAULT_PASSWORD` dari `DatabaseManager`. Bila konfigurasi tidak ada, lempar `StorageException` dengan pesan jelas.
  2. Jalankan seeder hanya bila variabel lingkungan `CAMPUSFIND_SEED_DEMO=true` atau argumen `--demo`.
  3. Untuk admin pertama, baca kata sandi dari `CAMPUSFIND_ADMIN_PASSWORD`, atau buat kata sandi acak dan cetak sekali di log. Tambahkan flag `wajibGantiPassword` pada `User` dan paksa ganti saat login pertama.
  4. Ganti password di `docker-compose.yml` memakai `${POSTGRES_PASSWORD}` dari file `.env` (dan masukkan `.env` ke `.gitignore`).
  5. Pastikan `database.properties` tidak ikut dibagikan. Cukup bagikan `database.properties.example`.
- **Catatan:** bila kata sandi `campusfind`/`password123`/`admin123` pernah dipakai di tempat lain atau repo publik, anggap sudah bocor dan ganti.

### K4. Deserialisasi Java dari file data

- **Lokasi:** `repository/FileDataStore.java`, memakai `ObjectInputStream.readObject()` pada `data/campusfind.dat`.
- **Masalah:** deserialisasi tanpa filter dari file yang bisa diubah adalah celah keamanan klasik (eksekusi kode lewat gadget chain). Format biner juga rapuh bila kelas model berubah. Terbukti dari adanya `campusfind.dat.corrupt-...` di folder `data`.
- **Perbaikan (pilih satu):**
  - **Disarankan:** hapus penyimpanan file dan wajibkan PostgreSQL (lihat T4). Jauh lebih sederhana.
  - **Bila fallback file harus ada:** simpan sebagai JSON (Jackson atau Gson) dengan versi skema, bukan serialisasi Java.
  - **Langkah minimum:** pasang `ObjectInputFilter` yang hanya mengizinkan kelas `com.campusfind.model.*` dan kelas koleksi Java:

```java
ObjectInputFilter filter = ObjectInputFilter.Config.createFilter(
    "com.campusfind.model.*;java.util.*;java.time.*;java.lang.*;!*");
ois.setObjectInputFilter(filter);
```

## 3. Masalah Tinggi

### T1. Kebijakan kata sandi dan hashing

- **Lokasi:** `util/PasswordUtil.java`, `AuthService.daftarMahasiswa`, `AuthService.tambahPetugasOlehAdmin`.
- **Masalah:**
  - Minimal hanya 6 karakter.
  - PBKDF2-HMAC-SHA256 memakai 120.000 iterasi. Rekomendasi OWASP saat ini sekitar 600.000.
  - Kata sandi teks biasa lama masih bisa diverifikasi.
  - Tidak ada pembatasan percobaan login.
- **Perbaikan:**
  1. Buat `PasswordPolicy` (minimal 10 karakter, bukan sama dengan NIM/email) dan pakai di semua tempat yang menerima kata sandi.
  2. Naikkan `ITERATIONS` ke 600\_000. Hash lama tetap valid karena jumlah iterasi tersimpan di dalam string hash. Rehash saat login bila iterasi lebih rendah dari standar.
  3. Jalankan migrasi sekali untuk menghash semua kata sandi teks biasa yang tersisa, lalu hapus cabang `!isHashed` di `verify`.
  4. Tambahkan penghitung gagal login per email (misal 5 kali gagal, kunci 5 menit). Simpan di memori atau tabel `login_attempt`. Jangan bocorkan apakah email atau kata sandi yang salah (sudah benar sekarang).
- **Tes yang perlu ditambah:** kata sandi lemah ditolak, akun terkunci setelah 5 kali gagal, hash lama di-upgrade setelah login.

### T2. Upload bukti belum aman sepenuhnya

- **Lokasi:** `service/KlaimService.java` (`copyBukti`), `validation/KlaimValidator.java`.
- **Masalah:**
  - Validasi ukuran dan magic number ada di validator UI, tetapi `KlaimService.ajukan` tidak memanggilnya. Service yang dipanggil dari tempat lain melewati validasi.
  - `copyBukti` memakai ekstensi dari nama file asli apa adanya.
  - Berkas bukti (bisa berisi KTP/KTM) disimpan di `data/bukti` tanpa enkripsi dan tanpa kontrol akses.
  - Path `data/bukti` relatif terhadap direktori kerja, sehingga tes dan aplikasi menulis ke tempat yang berbeda-beda (661 berkas menumpuk di folder ini).
- **Perbaikan:**
  1. Panggil `KlaimValidator.validateBukti(buktiFile)` di awal `ajukan` dan lempar `ValidationException` bila gagal.
  2. Di `copyBukti`, izinkan hanya ekstensi `jpg`, `jpeg`, `png`, `pdf` (whitelist) dan tolak sisanya.
  3. Jadikan direktori bukti dapat dikonfigurasi (injeksi `Path` lewat konstruktor, default dari properti `campusfind.data.dir`).
  4. Di tes, pakai `@TempDir` supaya tidak mengotori `data/`.
  5. Pertimbangkan menyimpan bukti di tabel DB (`bytea`) atau mengenkripsi berkas, serta hapus bukti setelah klaim selesai dan melewati masa retensi (lihat R5).

### T3. Klaim ganda saat banyak klien

- **Lokasi:** `KlaimService.ajukan`, `setujui`, `tolak` (`synchronized`).
- **Masalah:** `synchronized` hanya melindungi satu proses JVM. Bila beberapa komputer memakai satu database, dua mahasiswa bisa lolos pengecekan "tidak ada klaim aktif" pada waktu yang sama.
- **Perbaikan:** jadikan database sebagai penjaga aturan.

```sql
CREATE UNIQUE INDEX uq_klaim_aktif_per_item
  ON klaim (item_id)
  WHERE status IN ('DIAJUKAN', 'DISETUJUI');
```

- Tangkap `SQLException` dengan SQLState `23505` di `JdbcKlaimRepository.save` dan ubah menjadi `KlaimGandaException`.
- Bungkus `ajukan`, `setujui`, dan `tolak` dalam transaksi (`setAutoCommit(false)`, commit/rollback) supaya perubahan status klaim, status barang, dan notifikasi atomik.
- Sesuaikan nama tabel dan kolom dengan skema di `DatabaseSchema.java`.

### T4. Fallback diam-diam ke file saat DB mati

- **Lokasi:** `App.main`, blok `catch (StorageException e)`.
- **Masalah:** aplikasi pindah ke `data/campusfind.dat` dan hanya menampilkan peringatan. Data lalu terpecah antara DB dan file tanpa sinkronisasi, dan K4 ikut aktif.
- **Perbaikan:**
  - Hapus fallback. Tampilkan dialog "Database tidak dapat dihubungi" dengan petunjuk (`docker compose up -d`, cek `database.properties`) lalu keluar.
  - Bila fallback tetap diperlukan untuk demo, aktifkan hanya dengan flag eksplisit `--offline-demo` dan beri banner permanen di UI "MODE OFFLINE: data tidak tersinkron".
  - Hapus `FileDataStore` dan semua `File*Repository` bila fallback dibuang (kurangi sekitar 7 kelas dan 1 jalur tes).

## 4. Masalah Sedang (Desain dan Logika)

### S1. Query tidak efisien

- **Lokasi:** `KlaimService.ajukan` (`klaimRepository.findAll().stream().anyMatch(...)`), dan kemungkinan di service lain. Cari dengan `grep -rn "findAll().stream" src/main`.
- **Perbaikan:** tambahkan method khusus di `KlaimRepository`, misalnya `existsAktifByItemId(String itemId)` dan `findByItemId`, lalu implementasikan dengan `WHERE` di `JdbcKlaimRepository`. Tambahkan indeks pada `item_id` dan `status`.

### S2. Pengklaim dibuat ulang dari panjang NIM

- **Lokasi:** `KlaimService.ajukan`, langkah 5 (`nomorIdentitas.length() == ServicePolicy.NIM_LENGTH`).
- **Masalah:** objek `Mahasiswa` atau `Petugas` baru dibuat dari panjang string. Secara domain salah, dan data user asli (email, status aktif) tidak dipakai.
- **Perbaikan:** ubah parameter `ajukan` menjadi menerima `User pengklaim` (dari `AppSession`) atau ambil dari `userRepository.findById`. Tolak bila akun tidak ditemukan atau tidak aktif. Dengan begitu parameter `namaPengklaim` dan `nomorIdentitas` terpisah tidak perlu lagi.

### S3. Ganti role dengan membuat objek baru

- **Lokasi:** `AuthService.ubahRoleUser`.
- **Masalah:** membuat `User` pengganti lalu `save`. Rawan memutus relasi atau gagal bila role disimpan sebagai tipe terpisah di DB.
- **Perbaikan:** simpan `role` sebagai kolom di tabel `users` dan ubah dengan `UPDATE users SET role = ? WHERE id = ?`. Buat objek `User` hanya saat dibaca lewat `JdbcUserFactory`. Tambahkan tes: setelah ganti role, laporan dan klaim lama tetap terhubung. Catat perubahan role ke audit log (S7 di bawah).

### S4. QR code mudah ditebak

- **Lokasi:** `service/QRCodeService.generateUniqueCode`.
- **Masalah:** kode hanya `"QR-" + itemId`. ID berurutan sehingga mudah ditebak atau dipalsukan.
- **Perbaikan:**
  - Buat token acak: `QR-` + 12 karakter dari `SecureRandom` (Base32), simpan di kolom `qr_token` (unik) pada tabel item.
  - Tambahkan alur nyata: petugas memindai QR (`decodeQRFromFile` sudah ada) lalu sistem mencari item lewat token dan membuka detail untuk serah-terima.
  - Bila ingin tanpa lookup DB, tambahkan tanda tangan HMAC pada payload.

### S5. Matching terlalu sederhana

- **Lokasi:** `service/TokenOverlapStrategy.java`, `WeightedAttributeStrategy.java`.
- **Masalah:** hanya persentase token yang sama. Tidak ada normalisasi (tanda baca sudah ditangani, tetapi tidak ada sinonim, singkatan, atau toleransi salah ketik). Token dengan panjang 1 karakter dibuang, sehingga ciri seperti "A1" atau angka satu digit hilang. Kata umum ("merk", "warna") ikut menaikkan skor.
- **Perbaikan bertahap:**
  1. Buang stopword ("dan", "yang", "merk", "warna", "ada").
  2. Tambah toleransi salah ketik dengan Levenshtein jarak 1 untuk token sepanjang 5 karakter atau lebih.
  3. Tambah kamus sinonim kecil (hitam/black, biru/blue, dst).
  4. Gunakan `WeightedAttributeStrategy` (kategori, warna, lokasi, waktu) sebagai skor utama, dan jadikan skor ciri rahasia hanya sebagai saran ke petugas.
  5. Tulis tes dengan kasus klaim palsu yang menebak kata umum, pastikan skornya rendah.
- **Prinsip:** skor adalah alat bantu. Keputusan serah-terima tetap oleh petugas.

### S6. Kelas UI terlalu besar

- **Lokasi:** `LoginPage` (1.570 baris), `AdminPage` (1.651), `PetugasPage` (1.319), `KlaimPage` (821).
- **Perbaikan:**
  - Pecah per tab/panel menjadi kelas sendiri, misalnya `AdminPage` menjadi `AdminUsersPanel`, `AdminPosPanel`, `AdminStatistikPanel`.
  - Pisahkan logika dari tampilan: tiap halaman punya presenter/controller kecil yang memanggil service, sehingga logika bisa dites tanpa Swing.
  - Pindahkan warna, ukuran, dan font hardcode ke `ui/theme`.
  - Jalankan operasi lambat (DB, I/O) di `SwingWorker`. Saat ini hanya 7 file yang memakainya, sedangkan halaman lain berpotensi membekukan UI.
  - Kerjakan satu halaman per iterasi, mulai dari `LoginPage`.

### S7. Audit log belum kuat

- **Lokasi:** `PetugasAuditRepository`, log `LOG.info` di `KlaimService`.
- **Masalah:** persetujuan/penolakan klaim, perubahan role, dan penonaktifan akun tidak semuanya tercatat permanen dengan siapa, apa, dan kapan.
- **Perbaikan:** buat tabel `audit_log(id, waktu, aktor_id, aksi, target_type, target_id, detail)`, tulis dari `KlaimService.setujui/tolak`, `AuthService.ubahRoleUser/ubahStatusAktifUser`, dan serah-terima barang. Jangan sediakan operasi ubah/hapus untuk tabel ini.

## 5. Masalah Rendah (Rekayasa dan Kerapian)

### R1. Struktur Maven tidak standar

- **Masalah:** `pom.xml` mengatur `<sourceDirectory>${project.basedir}/src/main</sourceDirectory>`, sedangkan paket Java adalah `com.campusfind.*`. Folder tidak mengikuti paket (misal `src/main/model/Admin.java`).
- **Perbaikan:**

```bash
mkdir -p src/main/java/com/campusfind
git mv src/main/App.java src/main/java/com/campusfind/App.java
for d in exception integration legacy model repository service tools ui util validation; do
  git mv src/main/$d src/main/java/com/campusfind/$d
done
```

Lalu hapus baris `<sourceDirectory>` dari `pom.xml`, jalankan `mvn clean test`, dan perbaiki bila ada impor yang salah. Tes sudah memakai `src/test/java/com/campusfind`, jadi hanya sumber utama yang perlu dipindah. Hapus juga `*.iml` dan `.idea` dari repo.

### R2. Repositori kotor dan skrip terikat ke satu komputer

- **Temuan:** `.DS_Store` di beberapa folder, `__MACOSX`, `.git/index 2..7` (salinan indeks), `.m2-repo/` (JAR dependensi), `target/`, `data/` (3 MB, 661 berkas bukti), `database.properties`.
- **Perbaikan:**
  1. Perluas `.gitignore`: `.DS_Store`, `**/.DS_Store`, `target/`, `data/`, `.m2-repo/`, `.env`, `*.iml`, `.idea/`, `database.properties`.
  2. Bila sudah pernah ter-commit, lepas dari git: `git rm -r --cached .m2-repo data target .idea`.
  3. Hapus `.m2-repo`. Gunakan cache Maven standar (`~/.m2`).
  4. Ganti `run.sh`, `run.bat`, dan `run-javac.bat` dengan satu perintah Maven (`mvn -q compile exec:java`) atau bangun satu JAR dengan `maven-shade-plugin`. Hapus path `/home/bp007/.jdks/...`.
  5. Kirim zip dengan `git archive` atau `git clone` bersih, bukan menyalin folder kerja.

### R3. Dokumentasi, CI, dan kualitas kode

- **Tambahkan `README.md`** berisi: tujuan, prasyarat (JDK 17+, Docker), cara menjalankan, akun demo (hanya untuk mode demo), struktur paket, dan cara menjalankan tes. Satukan `DATABASE.md` (hapus bagian Homebrew yang spesifik Mac, atau tandai opsional) dan `INTEGRATION.md`.
- **CI:** buat `.github/workflows/ci.yml` yang menjalankan `mvn -B verify` dengan `postgres:16` sebagai service.
- **Analisis statis:** pasang Checkstyle atau SpotBugs di `pom.xml`, karena PRD menyebut "Typecheck/lint passes" tetapi belum ada alatnya.
- **Cakupan tes:** pasang JaCoCo dan targetkan minimal 70% untuk paket `service` dan `validation`.
- **Pemindaian dependensi:** jalankan `org.owasp:dependency-check-maven` secara berkala.
- **Isolasi tes:** semua tes yang menulis berkas atau memakai DB harus memakai `@TempDir` atau skema/DB tes terpisah (Testcontainers atau `campusfind_test`).

### R4. Kode warisan dan duplikasi

- **Temuan:**
  - Paket `legacy/` (`LegacyMain`, `FormPelaporanMahasiswa`, `MahasiswaDashboardPanel`, `PetugasDashboardPanel`, `LaporanMahasiswaItem`) berdampingan dengan `ui/pages`.
  - Status `MENUNGGU_VERIFIKASI` sudah `@Deprecated` tetapi masih dipakai di `KlaimService`.
  - Adapter integrasi (`StatusMapper`, `KlaimStatusFormatter`, `DevPetugasSimulator`) ada karena dua modul digabung.
  - Pasangan repository File dan Jdbc untuk setiap entitas.
- **Perbaikan:**
  1. Pastikan tidak ada kelas di luar `legacy/` yang mengimpornya, lalu hapus paket itu.
  2. Migrasikan data `MENUNGGU_VERIFIKASI` menjadi `DIAJUKAN`, hapus nilai enum-nya dan helper `isStatusDiajukan`.
  3. Setelah `PetugasPage` memakai `KlaimService` langsung, hapus adapter integrasi yang tidak terpakai.
  4. Setelah T4 selesai, hapus `File*Repository`.
  5. Pindahkan `DevPetugasSimulator` dan `tools/*` ke `src/test` atau modul terpisah bila hanya dipakai pengembang.

### R5. Fitur yang belum ada

| Fitur | Saran implementasi |
| --- | --- |
| Kebijakan retensi | Job saat startup: arsipkan barang yang tidak diklaim setelah N bulan dan hapus berkas bukti setelah klaim selesai. |
| Ekspor laporan | Ekspor statistik ke CSV/PDF (Apache POI atau OpenPDF) dari `StatistikService`. |
| Aksesibilitas | Navigasi keyboard, label akses, kontras warna, ukuran font dapat diatur. |
| Sesi | Timeout otomatis bila tidak aktif, terutama untuk akun petugas dan admin. |

## 6. Checklist Kerja

### Fase 1: Keamanan (kerjakan lebih dulu)

- [x] K1: hapus `login(nomor, nama, role)` dan `login(nomor)`
- [x] K2: hapus mode demo di `loginWithEmail`, wajibkan repository non-null
- [x] K3: hapus `DEFAULT_PASSWORD`, seed demo hanya dengan flag, ganti kata sandi admin
- [x] K4: hapus atau amankan `FileDataStore`
- [x] T1: `PasswordPolicy`, naikkan iterasi PBKDF2, rate limit login, migrasi hash
- [x] T2: validasi bukti di service, whitelist ekstensi, direktori bukti dapat dikonfigurasi
- [x] T3: unique partial index dan transaksi pada klaim
- [x] T4: hapus atau eksplisitkan fallback file

### Fase 2: Kerapian build

- [x] R1: pindah ke `src/main/java/com/campusfind/...`
- [x] R2: bersihkan `.gitignore`, hapus `.m2-repo`, `.DS_Store`, skrip hardcode
- [x] R3: `README.md`, CI, JaCoCo, Checkstyle/SpotBugs, tes memakai `@TempDir`

### Fase 3: Logika dan desain

- [x] S1: query terarah di repository
- [x] S2: pengklaim diambil dari user asli
- [x] S3: role sebagai kolom
- [x] S4: QR token acak dan alur pemindaian
- [x] S5: perbaiki matching dan tambah tes kasus klaim palsu
- [x] S7: audit log permanen
- [x] R4: hapus `legacy/`, status deprecated, adapter yang tidak terpakai
- [x] S6: pecah kelas UI satu per satu (`AdminBarChartPanel`, `AdminUsersPanel`)

### Fase 4: Fitur lanjutan

- [x] R5: retensi data otomatis (`DataRetentionService`), ekspor laporan CSV (`StatistikService`), timeout sesi otomatis (`AppSession`/`AppFrame`)

## 7. Saran Umum

1. **Kerjakan dalam cabang kecil.** Satu masalah satu cabang dan satu pull request, supaya mudah ditinjau dan dibatalkan bila ada yang rusak.
2. **Tulis tes sebelum memperbaiki.** Untuk K1 sampai T3, buat dulu tes yang gagal (misal "login tanpa kata sandi harus ditolak"), lalu perbaiki sampai lulus.
3. **Satu sumber kebenaran untuk data.** PostgreSQL saja. Dua jalur penyimpanan melipatgandakan bug.
4. **Aturan bisnis di service atau database, bukan di UI.** Validasi, otorisasi, dan konsistensi tidak boleh bergantung pada layar yang memanggilnya.
5. **Pisahkan mode demo dari produksi.** Akun contoh, data seed, dan simulator hanya aktif dengan flag eksplisit.
6. **Anggap semua input tidak tepercaya:** berkas unggahan, teks pengguna, dan isi file data.
7. **Rapikan bahasa kode.** Pilih satu konvensi (misal nama kelas dan komentar Indonesia, atau semuanya Inggris) lalu ikuti.
8. **Untuk penilaian mata kuliah OOP:** semua konsep di PRD (abstract class, interface, polimorfisme, Strategy, Factory, generics) sudah terlihat di kode. Setelah perbaikan di atas, buat satu halaman diagram kelas dan tabel pemetaan konsep ke file, supaya penilai mudah memverifikasi.
