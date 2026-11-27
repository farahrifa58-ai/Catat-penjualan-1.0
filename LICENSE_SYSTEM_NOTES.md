# Catatan Struktur Sistem Lisensi Catat Jualan

Sistem pengecekan kode aktivasi & kunci 1 perangkat saat ini dinonaktifkan sementara (`AppConfig.REQUIRE_LICENSE_ACTIVATION = false`) agar pengguna bisa langsung masuk dengan akun Google tanpa kode lisensi, sembari tetap menyimpan seluruh data usaha di Firestore.

Seluruh struktur inti tetap dipertahankan agar mudah diaktifkan kembali saat aplikasi siap dipublikasikan:

## 1. Struktur Koleksi Firestore (`firebase-blueprint.json` & `firestore.rules`)
- **`/activation_codes/{codeId}`**:
  - `status`: `"available"` | `"used"`
  - `createdByUid`: UID admin pembuat kode
  - `createdAt`: server timestamp
  - `usedByUid`, `usedByEmail`, `usedByBusinessName`, `usedAt`: diisi secara atomik saat pembeli menukarkan kode.
- **`/users/{userId}`**:
  - Menyimpan `licenseCode` (sementara `"OPEN-ACCESS"` saat mode terbuka, atau kode aktivasi pembeli / `"ADMIN-OWNER"` saat mode lisensi aktif), `registeredDeviceId`, `active`, `seededDefaults`, dan profil usaha.
- **`/users/{userId}/(menus|stalls|stall_prices|deposits|deposit_items|payments|expenses)`**:
  - Seluruh data operasional tetap terisolasi per akun Google (`request.auth.uid == userId`).

## 2. Langkah Mengaktifkan Kembali Sistem Lisensi Nanti
1. **`app/src/main/java/com/example/util/AppConfig.kt`**:
   - Ubah `REQUIRE_LICENSE_ACTIVATION = true`.
2. **`firestore.rules`**:
   - Hapus baris `incoming().licenseCode == 'OPEN-ACCESS' ||` pada aturan `match /users/{userId}` → `allow create`, lalu deploy ulang rules.
3. **`app/src/main/res/values/firebase_applet_config.xml` & `firebase.json`**:
   - Samakan `firestore_database_id` dengan database bersama aplikasi License Manager (jika memakai database terpisah) dan pastikan rules gabungan sudah diterapkan di database tersebut.
4. **`app/src/main/java/com/example/ui/screens/AuthScreen.kt`**:
   - Tampilkan kembali tab **Aktivasi Baru** & form input `businessName` + `activationCode` yang memanggil `authViewModel.registerAndActivateWithGoogle(...)` dan `authViewModel.activateSignedInAccount(...)` (kedua method beserta `AuthLicenseRepository.activateBuyerAccount(...)` masih tersimpan bersih di codebase).
5. **`app/src/main/java/com/example/model/AppStrings.kt`**:
   - Seluruh key string lisensi (`authTabDaftar`, `authKodeAktivasiLabel`, `authBeliKodeAktivasi`, `authErrorInvalidCode`, `authErrorDeviceMismatch`, dll.) masih tersedia dan siap dipakai ulang.
