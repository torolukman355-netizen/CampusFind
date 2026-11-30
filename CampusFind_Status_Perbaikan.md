# CampusFind: Daftar Temuan dan Status Perbaikan

Sumber: review kode `CampusFind_1.zip` (kode dibaca saja; aplikasi dan tes belum dijalankan). Estimasi jam adalah perkiraan kasar, bukan data terukur.

## Ringkasan

**7 dari 25 temuan selesai (28%)**, 10 sebagian, 8 belum. Sisa pekerjaan sekitar **111,5 jam**, 80 jam di antaranya dari S6 dan R5 (tanpa keduanya sekitar 31,5 jam).

| ID | Prioritas | Temuan | Status | Sisa (jam) | Fase |
|---|---|---|---|---:|---|
| K1 | Kritis | Login tanpa kata sandi yang membuat akun otomatis | Selesai | - | - |
| K2 | Kritis | Mode demo login berdasarkan isi email | Selesai | - | - |
| K3 | Kritis | Kredensial default dan akun seed lemah | Sebagian | 2 | 1 |
| K4 | Kritis | Deserialisasi Java dari file data | Sebagian | 3 | 2 |
| T1 | Tinggi | Kebijakan kata sandi, hashing, dan rate limit | Sebagian | 3 | 2 |
| T2 | Tinggi | Upload bukti klaim | Selesai | - | - |
| T3 | Tinggi | Klaim ganda saat banyak klien | Selesai | - | - |
| T4 | Tinggi | Fallback diam-diam ke file saat DB mati | Selesai | - | - |
| N1 | Tinggi | Tidak ada .gitignore; file sampah dan kredensial ikut terbawa | Belum | 0,5 | 1 |
| N2 | Tinggi | Password DB tidak sinkron antara database.properties dan docker-compose | Belum | 0,5 | 1 |
| S1 | Sedang | Query findAll().stream() tidak efisien | Belum | 2 | 2 |
| S2 | Sedang | Pengklaim dibuat ulang dari panjang NIM | Sebagian | 1 | 2 |
| S3 | Sedang | Ganti role dengan membuat objek User baru | Belum | 2 | 2 |
| S4 | Sedang | QR code mudah ditebak | Sebagian | 1,5 | 2 |
| S5 | Sedang | Matching terlalu sederhana | Sebagian | 1 | 3 |
| S6 | Sedang | Kelas UI terlalu besar | Belum | 40 | 5 |
| S7 | Sedang | Audit log belum menyeluruh | Sebagian | 2 | 3 |
| N3 | Sedang | Status MENUNGGU_VERIFIKASI (deprecated) masih dipakai 15 kali | Belum | 2 | 3 |
| N4 | Sedang | Tes belum sepenuhnya terisolasi | Belum | 3 | 4 |
| R1 | Rendah | Struktur Maven tidak standar | Selesai | - | - |
| R2 | Rendah | Skrip run terikat ke satu komputer | Selesai | - | - |
| R3 | Rendah | README, CI, analisis statis, cakupan tes | Sebagian | 4 | 4 |
| R4 | Rendah | Kode warisan dan duplikasi | Sebagian | 3 | 3 |
| N5 | Rendah | DATABASE.md dan INTEGRATION.md belum disinkronkan | Belum | 1 | 4 |
| R5 | Rendah | Fitur yang belum ada | Sebagian | 40 | 5 |

## Detail per Temuan

### Prioritas Kritis

#### K1. Login tanpa kata sandi yang membuat akun otomatis

- **Kategori:** Keamanan
- **Status:** Selesai
- **Sudah dilakukan:** Method login(nomor, nama, role) dihapus; hanya loginWithEmail yang tersisa.
- **Yang masih kurang / tindakan:** -
- **Lokasi:** `service/AuthService.java`
- **Estimasi sisa:** - jam | **Fase:** -

#### K2. Mode demo login berdasarkan isi email

- **Kategori:** Keamanan
- **Status:** Selesai
- **Sudah dilakukan:** Konstruktor memakai requireNonNull; blok demo dihapus.
- **Yang masih kurang / tindakan:** Opsional: hapus cek userRepository == null yang tersisa (kode mati) di baris sekitar 215, 243, 286, 333.
- **Lokasi:** `service/AuthService.java`
- **Estimasi sisa:** - jam | **Fase:** -

#### K3. Kredensial default dan akun seed lemah

- **Kategori:** Keamanan
- **Status:** Sebagian
- **Sudah dilakukan:** Password DB default dihapus; seed hanya dengan --demo atau CAMPUSFIND_SEED_DEMO; admin awal dari CAMPUSFIND_ADMIN_PASSWORD atau acak; docker-compose wajib POSTGRES_PASSWORD.
- **Yang masih kurang / tindakan:** Tambah flag wajib ganti kata sandi saat login pertama. Kata sandi seed password123 masih tertanam di seeder (kini hanya aktif dengan --demo).
- **Lokasi:** `repository/DatabaseSeeder.java, model/User.java`
- **Estimasi sisa:** 2 jam | **Fase:** 1

#### K4. Deserialisasi Java dari file data

- **Kategori:** Keamanan
- **Status:** Sebagian
- **Sudah dilakukan:** ObjectInputFilter sudah terpasang di FileDataStore.
- **Yang masih kurang / tindakan:** Hapus FileDataStore dan 6 File*Repository bila mode offline tidak dibutuhkan, atau ganti ke JSON.
- **Lokasi:** `repository/FileDataStore.java, repository/File*Repository.java`
- **Estimasi sisa:** 3 jam | **Fase:** 2

### Prioritas Tinggi

#### T1. Kebijakan kata sandi, hashing, dan rate limit

- **Kategori:** Keamanan
- **Status:** Sebagian
- **Sudah dilakukan:** PasswordPolicy (min. 10 karakter), PBKDF2 600.000 iterasi, needsRehash, kunci akun setelah 5 kali gagal selama 5 menit.
- **Yang masih kurang / tindakan:** Kunci login hanya di memori (hilang saat restart, tidak berlaku lintas komputer). Cabang kata sandi teks biasa di verify masih ada; migrasi hash belum dilakukan.
- **Lokasi:** `util/PasswordUtil.java, service/AuthService.java`
- **Estimasi sisa:** 3 jam | **Fase:** 2

#### T2. Upload bukti klaim

- **Kategori:** Keamanan
- **Status:** Selesai
- **Sudah dilakukan:** validateBukti dipanggil di ajukan; whitelist ekstensi jpg/jpeg/png/pdf; direktori bukti dapat dikonfigurasi lewat campusfind.data.dir.
- **Yang masih kurang / tindakan:** -
- **Lokasi:** `service/KlaimService.java`
- **Estimasi sisa:** - jam | **Fase:** -

#### T3. Klaim ganda saat banyak klien

- **Kategori:** Data
- **Status:** Selesai
- **Sudah dilakukan:** Unique partial index ux_klaim_aktif; error 23505 diubah menjadi KlaimGandaException.
- **Yang masih kurang / tindakan:** Opsional: ganti rollback manual di ajukan dengan transaksi DB penuh.
- **Lokasi:** `repository/DatabaseSchema.java, repository/JdbcKlaimRepository.java`
- **Estimasi sisa:** - jam | **Fase:** -

#### T4. Fallback diam-diam ke file saat DB mati

- **Kategori:** Arsitektur
- **Status:** Selesai
- **Sudah dilakukan:** Fallback hanya dengan flag --offline-demo, ada banner peringatan; tanpa flag aplikasi menampilkan dialog dan keluar.
- **Yang masih kurang / tindakan:** -
- **Lokasi:** `App.java`
- **Estimasi sisa:** - jam | **Fase:** -

#### N1. Tidak ada .gitignore; file sampah dan kredensial ikut terbawa

- **Kategori:** Keamanan
- **Status:** Belum
- **Sudah dilakukan:** -
- **Yang masih kurang / tindakan:** Buat .gitignore (.DS_Store, *.iml, .idea/, target/, data/, .env, database.properties). Jalankan git rm --cached untuk yang sudah ter-commit. Hapus 4 file .DS_Store dan CampusFind.iml.
- **Lokasi:** `Root proyek`
- **Estimasi sisa:** 0,5 jam | **Fase:** 1

#### N2. Password DB tidak sinkron antara database.properties dan docker-compose

- **Kategori:** Konfigurasi
- **Status:** Belum
- **Sudah dilakukan:** -
- **Yang masih kurang / tindakan:** database.properties masih db.password=campusfind, sedangkan compose memakai POSTGRES_PASSWORD dari .env. Samakan keduanya, atau baca CAMPUSFIND_DB_PASSWORD dari .env.
- **Lokasi:** `database.properties, .env.example, docker-compose.yml`
- **Estimasi sisa:** 0,5 jam | **Fase:** 1

### Prioritas Sedang

#### S1. Query findAll().stream() tidak efisien

- **Kategori:** Performa
- **Status:** Belum
- **Sudah dilakukan:** -
- **Yang masih kurang / tindakan:** Ganti dengan query terarah (WHERE item_id = ?), mis. findByItemId. Titik: KlaimService baris 291, PetugasService baris 322, dan halaman UI (TemuanPage, KlaimPage, ProfilPage). Tambah indeks item_id dan status.
- **Lokasi:** `service/KlaimService.java, service/PetugasService.java, ui/pages/*`
- **Estimasi sisa:** 2 jam | **Fase:** 2

#### S2. Pengklaim dibuat ulang dari panjang NIM

- **Kategori:** Domain
- **Status:** Sebagian
- **Sudah dilakukan:** Jalur utama memakai userRepository.findById dan memeriksa akun aktif.
- **Yang masih kurang / tindakan:** Hapus cabang userRepository == null yang masih membuat Mahasiswa/Petugas dari panjang NIM; wajibkan repository di konstruktor.
- **Lokasi:** `service/KlaimService.java (baris 177-186)`
- **Estimasi sisa:** 1 jam | **Fase:** 2

#### S3. Ganti role dengan membuat objek User baru

- **Kategori:** Domain
- **Status:** Belum
- **Sudah dilakukan:** Sudah ada pencatatan audit UBAH_ROLE_USER.
- **Yang masih kurang / tindakan:** Simpan role sebagai kolom dan ubah dengan UPDATE role, bukan membuat objek pengganti. Tambah tes: laporan dan klaim lama tetap terhubung setelah role berubah.
- **Lokasi:** `service/AuthService.java (ubahRoleUser)`
- **Estimasi sisa:** 2 jam | **Fase:** 2

#### S4. QR code mudah ditebak

- **Kategori:** Keamanan
- **Status:** Sebagian
- **Sudah dilakukan:** Token acak dari SecureRandom, disimpan di Item.qrToken.
- **Yang masih kurang / tindakan:** Parameter itemId di generateUniqueCode tidak dipakai. Tambah unique constraint pada kolom token dan ulangi pembuatan bila bentrok.
- **Lokasi:** `service/QRCodeService.java, service/PetugasService.java`
- **Estimasi sisa:** 1,5 jam | **Fase:** 2

#### S5. Matching terlalu sederhana

- **Kategori:** Logika
- **Status:** Sebagian
- **Sudah dilakukan:** TokenOverlapStrategy: stopword, normalisasi sinonim, toleransi salah ketik (Levenshtein <= 1).
- **Yang masih kurang / tindakan:** Tambah tes kasus klaim palsu yang menebak kata umum; jadikan skor sebagai saran untuk petugas, bukan penentu.
- **Lokasi:** `service/TokenOverlapStrategy.java, service/WeightedAttributeStrategy.java`
- **Estimasi sisa:** 1 jam | **Fase:** 3

#### S6. Kelas UI terlalu besar

- **Kategori:** Arsitektur
- **Status:** Belum
- **Sudah dilakukan:** AdminPage turun dari 1.651 ke 1.140 baris.
- **Yang masih kurang / tindakan:** LoginPage 1.570 baris, PetugasPage 1.319, AdminPage 1.140. Pecah per panel, pisahkan logika ke controller, jalankan operasi lambat di SwingWorker. Kerjakan satu halaman per iterasi.
- **Lokasi:** `ui/pages/*`
- **Estimasi sisa:** 40 jam | **Fase:** 5

#### S7. Audit log belum menyeluruh

- **Kategori:** Data
- **Status:** Sebagian
- **Sudah dilakukan:** Tabel audit_log dan AuditLogRepository; dipakai untuk ubah role.
- **Yang masih kurang / tindakan:** Sambungkan ke setujui/tolak klaim, serah-terima barang, dan nonaktifkan akun. Pastikan tidak ada operasi ubah/hapus pada tabel ini.
- **Lokasi:** `service/KlaimService.java, service/PetugasService.java`
- **Estimasi sisa:** 2 jam | **Fase:** 3

#### N3. Status MENUNGGU_VERIFIKASI (deprecated) masih dipakai 15 kali

- **Kategori:** Kode
- **Status:** Belum
- **Sudah dilakukan:** -
- **Yang masih kurang / tindakan:** Migrasikan data lama ke DIAJUKAN, hapus nilai enum dan helper terkait, lalu perbarui unique index ux_klaim_aktif.
- **Lokasi:** `model/StatusKlaim.java, repository/DatabaseSchema.java`
- **Estimasi sisa:** 2 jam | **Fase:** 3

#### N4. Tes belum sepenuhnya terisolasi

- **Kategori:** Tes
- **Status:** Belum
- **Sudah dilakukan:** 13 dari 26 file tes sudah memakai @TempDir.
- **Yang masih kurang / tindakan:** Periksa 13 file sisanya agar tidak menulis ke data/. Jalankan mvn clean test dan periksa laporan JaCoCo.
- **Lokasi:** `src/test/java/com/campusfind/*`
- **Estimasi sisa:** 3 jam | **Fase:** 4

### Prioritas Rendah

#### R1. Struktur Maven tidak standar

- **Kategori:** Build
- **Status:** Selesai
- **Sudah dilakukan:** Sumber sudah di src/main/java/com/campusfind/...; sourceDirectory kustom dihapus dari pom.xml.
- **Yang masih kurang / tindakan:** -
- **Lokasi:** `pom.xml, src/`
- **Estimasi sisa:** - jam | **Fase:** -

#### R2. Skrip run terikat ke satu komputer

- **Kategori:** Build
- **Status:** Selesai
- **Sudah dilakukan:** run.sh dan run.bat memakai mvn compile exec:java.
- **Yang masih kurang / tindakan:** -
- **Lokasi:** `run.sh, run.bat`
- **Estimasi sisa:** - jam | **Fase:** -

#### R3. README, CI, analisis statis, cakupan tes

- **Kategori:** Rekayasa
- **Status:** Sebagian
- **Sudah dilakukan:** README, GitHub Actions (mvn clean test dengan Postgres), JaCoCo.
- **Yang masih kurang / tindakan:** Tambah Checkstyle/SpotBugs, goal check JaCoCo dengan ambang batas, dan pemindaian dependensi (OWASP Dependency-Check).
- **Lokasi:** `pom.xml, .github/workflows/ci.yml`
- **Estimasi sisa:** 4 jam | **Fase:** 4

#### R4. Kode warisan dan duplikasi

- **Kategori:** Kode
- **Status:** Sebagian
- **Sudah dilakukan:** Paket legacy/ sudah dihapus.
- **Yang masih kurang / tindakan:** Hapus File*Repository bila fallback tidak dibutuhkan, hapus adapter integrasi yang tidak terpakai, pindahkan tools/ dan DevPetugasSimulator ke src/test bila hanya untuk pengembang.
- **Lokasi:** `repository/File*, integration/, tools/`
- **Estimasi sisa:** 3 jam | **Fase:** 3

#### N5. DATABASE.md dan INTEGRATION.md belum disinkronkan

- **Kategori:** Dokumentasi
- **Status:** Belum
- **Sudah dilakukan:** -
- **Yang masih kurang / tindakan:** Hapus bagian Homebrew (khusus Mac) di DATABASE.md; tambahkan daftar akun demo dan perilaku kunci login ke README.
- **Lokasi:** `DATABASE.md, INTEGRATION.md, README.md`
- **Estimasi sisa:** 1 jam | **Fase:** 4

#### R5. Fitur yang belum ada

- **Kategori:** Fitur
- **Status:** Sebagian
- **Sudah dilakukan:** DataRetentionService (retensi data).
- **Yang masih kurang / tindakan:** Pemulihan kata sandi, verifikasi email dan NIM, notifikasi di luar aplikasi, ekspor laporan (CSV/PDF), timeout sesi tidak aktif.
- **Lokasi:** `Baru`
- **Estimasi sisa:** 40 jam | **Fase:** 5

## Urutan Kerja

| Fase | Fokus | Temuan terkait | Selesai bila |
|---|---|---|---|
| 1 | Konfigurasi dan kredensial | N1, N2, K3 | Tidak ada file sampah atau kredensial di repo; password DB sinkron; admin wajib ganti kata sandi saat login pertama. |
| 2 | Keamanan dan logika inti | S2, S1, K4, T1, S3, S4 | Tidak ada cabang repository null; query terarah; kunci login tahan restart; role diubah lewat UPDATE; token QR unik. |
| 3 | Kebersihan data dan audit | N3, S7, R4, S5 | MENUNGGU_VERIFIKASI hilang; semua aksi penting masuk audit_log; kode warisan dihapus; tes klaim palsu lulus. |
| 4 | Kualitas rekayasa | N4, R3, N5 | Semua tes memakai @TempDir; CI menjalankan lint dan ambang cakupan; dokumentasi sinkron. |
| 5 | Refaktor UI dan fitur lanjutan | S6, R5 | Halaman UI terpecah per panel; pemulihan kata sandi, notifikasi, dan ekspor laporan tersedia. |

## Checklist

- [x] **K1** Login tanpa kata sandi yang membuat akun otomatis
- [x] **K2** Mode demo login berdasarkan isi email
- [x] **K3** Kredensial default dan akun seed lemah
- [ ] **K4** Deserialisasi Java dari file data
- [ ] **T1** Kebijakan kata sandi, hashing, dan rate limit
- [x] **T2** Upload bukti klaim
- [x] **T3** Klaim ganda saat banyak klien
- [x] **T4** Fallback diam-diam ke file saat DB mati
- [x] **N1** Tidak ada .gitignore; file sampah dan kredensial ikut terbawa
- [ ] **N2** Password DB tidak sinkron antara database.properties dan docker-compose
- [x] **S1** Query findAll().stream() tidak efisien
- [x] **S2** Pengklaim dibuat ulang dari panjang NIM
- [x] **S3** Ganti role dengan membuat objek User baru
- [x] **S4** QR code mudah ditebak
- [x] **S5** Matching terlalu sederhana
- [ ] **S6** Kelas UI terlalu besar
- [x] **S7** Audit log belum menyeluruh
- [x] **N3** Status MENUNGGU_VERIFIKASI (deprecated) masih dipakai 15 kali
- [x] **N4** Tes belum sepenuhnya terisolasi
- [x] **R1** Struktur Maven tidak standar
- [x] **R2** Skrip run terikat ke satu komputer
- [ ] **R3** README, CI, analisis statis, cakupan tes
- [ ] **R4** Kode warisan dan duplikasi
- [ ] **N5** DATABASE.md dan INTEGRATION.md belum disinkronkan
- [ ] **R5** Fitur yang belum ada
