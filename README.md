# CampusFind

Aplikasi desktop Java Swing untuk manajemen laporan barang hilang dan temuan (*Lost & Found*) di lingkungan kampus, dilengkapi sistem klaim berjenjang, pencocokan cerdas (*smart matching*), verifikasi petugas, QR serah-terima, dan panel administrator.

## Prasyarat

- **JDK 17+**
- **Apache Maven 3.9+**
- **Docker & Docker Compose** (atau PostgreSQL 16 lokal)

## Konfigurasi & Menjalankan Aplikasi

1. Salin file contoh konfigurasi:
   ```bash
   cp .env.example .env
   cp database.properties.example database.properties
   ```
   Sesuaikan kata sandi database pada `.env` dan `database.properties`.

2. Jalankan PostgreSQL dengan Docker:
   ```bash
   docker compose up -d
   ```

3. Jalankan aplikasi:
   ```bash
   mvn -q compile exec:java
   ```
   - Untuk mengisi data awal/demo: tambahkan `--demo` (atau set `CAMPUSFIND_SEED_DEMO=true` dan `CAMPUSFIND_ADMIN_PASSWORD`).
   - Untuk menjalankan mode demo offline tanpa PostgreSQL: tambahkan `--offline-demo`.

## Struktur Paket

- `src/main/java/com/campusfind/model`: entitas domain (`User`, `Mahasiswa`, `Petugas`, `Admin`, `Item`, `Klaim`, `Notification`, `PosPenyimpanan`)
- `src/main/java/com/campusfind/repository`: kontrak `Repositories`, implementasi `Jdbc*Repository`, fallback `FileRepositories`, helper `JdbcSupport`, serta `DatabaseManager`/`DatabaseSchema`
- `src/main/java/com/campusfind/service`: logika bisnis (`AuthService`, `ItemService`, `KlaimService`, `PetugasService`, `KandidatService`, `StatistikService`) dan modul matching (`Matching`)
- `src/main/java/com/campusfind/validation`: seluruh aturan validasi di `Validators` serta hasilnya di `ValidationResult`
- `src/main/java/com/campusfind/integration`: adapter modul Petugas di `Integration`
- `src/main/java/com/campusfind/ui`: antarmuka Swing (`AppFrame`, `pages/`, `components/`, `theme/`)
- `src/test/java/com/campusfind`: unit & integration tests (JUnit 5)

## Pengujian

Jalankan seluruh test suite dan hasilkan laporan cakupan JaCoCo (`target/site/jacoco/index.html`):

```bash
mvn clean test
```
