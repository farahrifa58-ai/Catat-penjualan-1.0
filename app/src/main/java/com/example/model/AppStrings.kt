package com.example.model

import androidx.compose.runtime.Immutable

enum class AppLanguage(val code: String, val displayName: String) {
    INDONESIAN("id", "Bahasa Indonesia"),
    ENGLISH("en", "English")
}

@Immutable
interface AppStrings {
    val appName: String
    val beranda: String
    val setoran: String
    val penjualan: String
    val riwayat: String
    val menu: String
    val lapak: String
    val pengaturan: String
    val tentangAplikasi: String

    // Summary Cards
    val summaryTitle: String
    val totalLapakDikirim: String
    val lapakUnit: String
    val totalHpp: String
    val totalDikirim: String
    val totalTerjual: String
    val totalSisa: String
    val totalOmzet: String
    val totalUangDiterima: String
    val sisaTagihanLapak: String
    val sisaPiutang: String
    val judulRiwayatDanLaporan: String

    // Beranda sections
    val setoranHariIni: String
    val belumAdaSetoranHariIni: String
    val buatSetoranPertama: String
    val statusPembayaran: String
    val menuTerlaris: String
    val belumAdaPenjualan: String
    val aktivitasTerakhir: String
    val tidakAdaAktivitas: String
    val hariIni: String
    val setoranLapakDefault: String
    val liburBadge: String
    val lapakLiburLabel: String
    val lapakLiburNoDelivery: String
    val itemUnit: String

    // Setoran Screen
    val catatSetoran: String
    val formSetoranSubtitle: String
    val tanggalSetoran: String
    val namaLapak: String
    val namaLapakHint: String
    val pilihLapakTujuanLabel: String
    val belumAdaLapakTerdaftar: String
    val pilihanAktivitasHariIni: String
    val setorMakanan: String
    val pencatatanLapakLibur: String
    val lapakTerpilih: String
    val lapakLiburDescTemplate: String
    val alasanLiburLabel: String
    val alasanLiburHint: String
    val simpanStatusLibur: String
    val jenisMakananDipilihTemplate: String
    val masukkanHargaLapak: String
    val itemDikirimTemplate: String
    val catatanTambahan: String
    val catatanHint: String
    val daftarMenuMakanan: String
    val tambahMenuSetoran: String
    val pilihMenu: String
    val jumlahKirim: String
    val hargaSatuan: String
    val totalMakananDikirim: String
    val simpanSetoran: String
    val updateSetoran: String
    val setoranBerhasilDisimpan: String
    val statusLiburBerhasilDicatat: String
    val setoranBerhasilDihapus: String
    val setoranValidasiError: String
    val listSetoranTitle: String
    val lapakWajibDipilih: String
    val hargaBelumDitentukan: String

    // Penjualan Screen
    val inputHasilPenjualan: String
    val pilihSetoranUntukPenjualan: String
    val pilihTokoLapakPenjualan: String
    val belumAdaSetoranSingkat: String
    val sudahDiUpdate: String
    val pilihTanggalSetoran: String
    val belumAdaSetoranUntukLapakTemplate: String
    val tokoIniFallback: String
    val lapakSedangLibur: String
    val lapakLiburSalesDescTemplate: String
    val catatanPrefix: String
    val tagihanLabel: String
    val totalSisaLabel: String
    val semuaLayak: String
    val semuaRusak: String
    val semuaKonsumsi: String
    val ringkasanTerjualSisaTemplate: String
    val peringatanKondisiBelumLengkap: String
    val dialogJumlahTerjualTitle: String
    val dialogTotalDikirimTemplate: String
    val dialogInputTerjualLabelTemplate: String
    val sisaOtomatis: String
    val terjual: String
    val dikirim: String
    val sisa: String
    val kondisiSisaMakanan: String
    val layakJual: String
    val rusakTidakLayak: String
    val konsumsiSendiri: String
    val statusAlokasiSisaLengkap: String
    val statusAlokasiSisaBelumLengkap: String
    val totalTagihanLapak: String
    val tagihanDihitungDariTerjual: String
    val simpanHasilPenjualan: String
    val penjualanBerhasilDisimpan: String
    val validasiTerjualMelebihiKirim: String
    val alokasikanSemua: String
    val ketukLapakSetoran: String
    val ketukLapakPenjualan: String
    val daftarLapakSetoran: String
    val siapDisetor: String
    val sudahSetorTanggalIniTemplate: String
    val draftDipilihTemplate: String
    val perluInputPenjualan: String

    // Pembayaran & Detail Transaksi
    val catatPembayaran: String
    val catatBayarSingkat: String
    val inputPenjualanSingkat: String
    val riwayatPembayaran: String
    val belumAdaPembayaran: String
    val uangDiterima: String
    val metodePembayaran: String
    val metodePrefix: String
    val tunai: String
    val transfer: String
    val qris: String
    val simpanPembayaran: String
    val pembayaranSusulan: String
    val pembayaranLunas: String
    val statusLunas: String
    val statusBelumLunas: String
    val statusDibayarSebagian: String
    val pembayaranBerhasilDisimpan: String
    val tidakAdaTransaksiDipilih: String
    val lapakLiburDetailDesc: String
    val hargaPrefix: String
    val kondisiPrefix: String
    val layakSingkat: String
    val rusakSingkat: String
    val konsumsiSingkat: String
    val hapusPembayaran: String
    val sisaTagihanPrefix: String
    val catatanLabel: String
    val catatanBayarHint: String

    // Riwayat & Laporan
    val tabRiwayat: String
    val tabLaporan: String
    val filterSemua: String
    val filterHariIni: String
    val filterMingguIni: String
    val filterBulanIni: String
    val cariLapak: String
    val belumAdaRiwayatTransaksi: String
    val laporanPrefix: String
    val transaksiTerfilterTemplate: String
    val kirimSingkat: String
    val jualSingkat: String
    val dibayarPrefix: String
    val detailLabel: String
    val lapakLiburHistoryNoDeposit: String
    val csvHeader: String
    val detailTransaksi: String
    val rincianMenu: String
    val hapusTransaksi: String
    val editTransaksi: String
    val konfirmasiHapusTransaksi: String
    val konfirmasiHapusDesc: String
    val batal: String
    val hapus: String
    val simpan: String
    val tutup: String
    val eksporCsv: String
    val bagikanLaporan: String
    val menuPalingBanyakSisa: String
    val makananRusak: String
    val grafikPenjualan: String
    val semuaLapak: String
    val laporanPerLapak: String
    val omzetPerLapak: String
    val menuTerlarisPerLapak: String

    // Menu & Lapak Management
    val manajemenMenu: String
    val tabDaftarMenu: String
    val tabDaftarLapak: String
    val menuMakananJudul: String
    val jenisMenuTerdaftarTemplate: String
    val informasiMenu: String
    val informasiMenuDesc: String
    val belumAdaMenuMakanan: String
    val belumAdaMenuMakananDesc: String
    val menuAktif: String
    val hppModal: String
    val hargaStandar: String
    val hargaStandarBerlakuTemplate: String
    val hargaKhususDiLapakLabel: String
    val daftarLapakDanHarga: String
    val lapakTerdaftarTemplate: String
    val informasiHargaLapak: String
    val informasiHargaLapakDesc: String
    val belumAdaLapakTerdaftarJudul: String
    val belumAdaLapakTerdaftarDesc: String
    val statusLapakLabel: String
    val hargaProdukDiLapakTemplate: String
    val hargaOtomatisSaatSetoran: String
    val belumAdaMenuAktifUntukLapak: String
    val belumDiisi: String
    val isiHppDanHarga: String
    val tambahProdukKeLapak: String
    val produkDisetorLapakLabel: String
    val belumAdaProdukDiLapak: String
    val pilihProdukDisetor: String
    val produkUnitTemplate: String
    val hapusDariLapak: String
    val hargaDiLapakKosongHint: String
    val labaPrefix: String
    val modalHppPrefix: String
    val fotoLapakOpsional: String
    val fotoMenuMakanan: String
    val pilihFoto: String
    val gantiFoto: String
    val contohLapakHint: String
    val lokasiJalanLapakHint: String
    val catatanLapakOpsional: String
    val catatanLapakHint: String
    val aturHargaJualLapakIni: String
    val standarPrefix: String
    val editMenuMakanan: String
    val contohMenuHint: String
    val contohSatuanHint: String
    val hppModalPerPorsi: String
    val contohHppHint: String
    val hargaJualStandar: String
    val contohHargaStandarHint: String
    val hargaJualMasingLapak: String
    val aturHargaBerbedaDesc: String
    val aturSingkat: String
    val statusPrefix: String
    val editSingkat: String
    val infoAturHargaNotice: String
    val hargaUntukMenuTemplate: String
    val tambahMenu: String
    val tambahMenuPendek: String
    val editMenu: String
    val hapusMenu: String
    val konfirmasiHapusMenu: String
    val namaMenu: String
    val namaMenuHint: String
    val hargaJual: String
    val satuan: String
    val statusMenu: String
    val aktif: String
    val nonaktif: String
    val snapshotPriceNotice: String
    val menuKosong: String
    val hargaKhususLapak: String
    val aturHargaPerLapak: String

    val manajemenLapak: String
    val tambahLapak: String
    val tambahLapakPendek: String
    val editLapak: String
    val hapusLapak: String
    val konfirmasiHapusLapak: String
    val namaLapakLabel: String
    val alamatLapak: String
    val pilihLapak: String
    val lapakKosong: String

    // Settings, Backup, Tutorial & About
    val judulPengaturan: String
    val temaDanBahasa: String
    val temaDanBahasaDesc: String
    val pilihanBahasa: String
    val temaTampilan: String
    val temaTerang: String
    val temaGelap: String
    val temaTerangSingkat: String
    val temaGelapSingkat: String
    val backupDanPemulihan: String
    val backupDanPemulihanDesc: String
    val terakhirBackupPrefix: String
    val belumPernahDicadangkan: String
    val backupKeGoogleDrive: String
    val bagikanBackup: String
    val pemulihanData: String
    val kirimSimpanBackupChooser: String
    val konfirmasiPulihkanJudul: String
    val konfirmasiPulihkanDesc: String
    val pulihkanSekarang: String
    val backupBerhasilDisimpanJudul: String
    val backupBerhasilDisimpanDesc: String
    val selesai: String
    val tutorialSingkat: String
    val tutorialSingkatDesc: String
    val tutorialHeaderTitle: String
    val tutorialHeaderSubtitle: String
    val tutorialStep1Title: String
    val tutorialStep1Desc: String
    val tutorialStep2Title: String
    val tutorialStep2Desc: String
    val tutorialStep3Title: String
    val tutorialStep3Desc: String
    val tutorialStep4Title: String
    val tutorialStep4Desc: String
    val tutorialStep5Title: String
    val tutorialStep5Desc: String
    val tutorialTipsTitle: String
    val tutorialTipsDesc: String
    val resetData: String
    val resetDataDesc: String
    val konfirmasiReset: String
    val dataKembaliKeAwal: String
    val tentangCatatJualan: String
    val deskripsiAplikasi: String
    val versiAplikasi: String
    val namaPengembang: String
    val developerRafline: String
    val madeWithCare: String
    val kembali: String
    val versiTrialLabel: String
    val fullVersionLabel: String
    val statusTrialBadge: String
    val statusFullBadge: String
    val kontakPrefix: String
    val batasTrialAboutDesc: String
    val versiPenuhAboutDesc: String
    val splashTagline: String

    // Trial dialogs & ViewModel messages
    val trialLimitTitleTemplate: String
    val trialLimitDescTemplate: String
    val hubungiViaEmail: String
    val kirimEmailVia: String
    val trialExpiredTitle: String
    val trialExpiredSubtitle: String
    val trialExpiredDescTemplate: String
    val dapatkanFullVersion: String
    val salinAlamatEmail: String
    val emailDisalinPrefix: String
    val silakanHubungiPrefix: String
    val msgLapakDitambahkan: String
    val msgLapakDiperbarui: String
    val msgLapakDihapus: String
    val msgHargaDisimpan: String
    val msgMenuDitambahkan: String
    val msgMenuDiperbarui: String
    val msgMenuDihapus: String
    val msgBackupDisimpan: String
    val msgRestoreBerhasil: String
    val msgRestoreGagal: String
    val msgTrialMaxLapakTemplate: String
    val msgTrialMaxProdukTemplate: String

    // Business Profile & Enhanced Settings
    val profilUsaha: String
    val ketukUntukEditProfil: String
    val editProfilUsaha: String
    val pratinjauLangsung: String
    val namaUsahaLabel: String
    val namaUsahaHint: String
    val taglineUsahaLabel: String
    val taglineUsahaHint: String
    val taglinePreviewPlaceholder: String
    val pilihIkonUsaha: String
    val pilihWarnaIkon: String
    val simpanProfil: String
    val profilBerhasilDisimpan: String
    val ketukUntukGantiTema: String
    val bahasaIndonesiaDesc: String
    val bahasaEnglishDesc: String

    // Authentication, Activation Code & Single Device Lock
    val authSubtitle: String
    val authTabMasuk: String
    val authTabDaftar: String
    val authMasukDenganGoogle: String
    val authDaftarDanAktifkan: String
    val authAktifkanAkunSekarang: String
    val authNamaUsahaLabel: String
    val authNamaUsahaHint: String
    val authKodeAktivasiLabel: String
    val authKodeAktivasiHint: String
    val authBeliKodeAktivasi: String
    val authInfoGoogleSignIn: String
    val authInfoAktivasiDibutuhkan: String
    val authAkunTerhubungPrefix: String
    val authGantiAkunGoogle: String
    val authErrorInvalidCode: String
    val authErrorDeviceMismatch: String
    val authErrorAccountDisabled: String
    val authErrorBusinessNameRequired: String
    val authErrorCodeRequired: String
    val authMemverifikasiSesi: String
    val authAktivasiBerhasil: String
    val authWhatsappPrefill: String

    // Settings Account & License Card
    val akunDanLisensi: String
    val akunTerhubungLabel: String
    val kodeLisensiLabel: String
    val perangkatTerikatLabel: String
    val keluarAkun: String
    val konfirmasiKeluarJudul: String
    val konfirmasiKeluarDesc: String
    val keluarSekarang: String

    // Operational Expenses, Capital & Net Profit
    val pengeluaranOperasionalDanModal: String
    val pengeluaranOperasionalDanModalDesc: String
    val tambahPengeluaran: String
    val kategoriPengeluaran: String
    val kategoriOperasional: String
    val kategoriModal: String
    val judulPengeluaran: String
    val judulPengeluaranHint: String
    val nominalPengeluaran: String
    val tanggalPengeluaran: String
    val totalPengeluaranLabel: String
    val totalBiayaOperasionalLabel: String
    val totalModalBahanLabel: String
    val belumAdaPengeluaran: String
    val msgPengeluaranDitambahkan: String
    val msgPengeluaranDihapus: String
    val konfirmasiHapusPengeluaran: String
    val hppTerjualLabel: String
    val labaKotorLabel: String
    val labaBersihLabel: String
    val rumusLabaBersihHint: String

    // 3-Format Report Download & Share
    val unduhDanBagikan: String
    val pilihFormatLaporan: String
    val pilihFormatLaporanDesc: String
    val formatPdfJudul: String
    val formatPdfDesc: String
    val formatExcelJudul: String
    val formatExcelDesc: String
    val formatGambarJudul: String
    val formatGambarDesc: String
    val simpanKePerangkat: String
    val bagikanSekarang: String
    val laporanTersimpanPrefix: String
    val gagalMembuatLaporan: String
}

private object IndonesianStrings : AppStrings {
    override val appName = "Catat Jualan"
    override val beranda = "Beranda"
    override val setoran = "Setoran"
    override val penjualan = "Penjualan"
    override val riwayat = "Riwayat"
    override val menu = "Menu"
    override val lapak = "Lapak"
    override val pengaturan = "Pengaturan"
    override val tentangAplikasi = "Tentang Aplikasi"

    override val summaryTitle = "Ringkasan Usaha"
    override val totalLapakDikirim = "Lapak Kirim"
    override val lapakUnit = "Lapak"
    override val totalHpp = "Total HPP"
    override val totalDikirim = "Dikirim"
    override val totalTerjual = "Terjual"
    override val totalSisa = "Sisa"
    override val totalOmzet = "Total Omzet"
    override val totalUangDiterima = "Diterima"
    override val sisaTagihanLapak = "Sisa Tagihan"
    override val sisaPiutang = "Piutang"
    override val judulRiwayatDanLaporan = "Riwayat & Laporan"

    override val setoranHariIni = "Setoran Hari Ini"
    override val belumAdaSetoranHariIni = "Belum ada setoran dicatat untuk tanggal ini"
    override val buatSetoranPertama = "Catat Setoran Baru"
    override val statusPembayaran = "Status Pembayaran"
    override val menuTerlaris = "Menu Paling Laris"
    override val belumAdaPenjualan = "Belum ada data penjualan tercatat"
    override val aktivitasTerakhir = "Aktivitas Terakhir"
    override val tidakAdaAktivitas = "Belum ada aktivitas transaksi"
    override val hariIni = "Hari Ini"
    override val setoranLapakDefault = "Setoran Lapak"
    override val liburBadge = "Libur"
    override val lapakLiburLabel = "Lapak Libur"
    override val lapakLiburNoDelivery = "Lapak Libur • Tidak ada pengiriman makanan"
    override val itemUnit = "item"

    override val catatSetoran = "Catat Setoran Lapak"
    override val formSetoranSubtitle = "Pilih lapak dan catat makanan yang dikirim pagi ini"
    override val tanggalSetoran = "Tanggal Setoran"
    override val namaLapak = "Lapak Tujuan"
    override val namaLapakHint = "Pilih lapak tujuan..."
    override val pilihLapakTujuanLabel = "Lapak Tujuan (Pilih Lapak):"
    override val belumAdaLapakTerdaftar = "Belum ada lapak terdaftar."
    override val pilihanAktivitasHariIni = "Pilihan Aktivitas Hari Ini:"
    override val setorMakanan = "Setor Makanan"
    override val pencatatanLapakLibur = "Pencatatan Lapak Libur"
    override val lapakTerpilih = "Lapak terpilih"
    override val lapakLiburDescTemplate = "Lapak \"%s\" akan dicatat LIBUR pada tanggal %s.\nTidak ada makanan yang disetor hari ini."
    override val alasanLiburLabel = "Alasan / Catatan Libur (Opsional)"
    override val alasanLiburHint = "Contoh: Lapak tutup, renovasi, hari libur"
    override val simpanStatusLibur = "Simpan Status Lapak Libur"
    override val jenisMakananDipilihTemplate = "%d jenis makanan dipilih"
    override val masukkanHargaLapak = "Masukkan harga lapak:"
    override val itemDikirimTemplate = "%d item dikirim"
    override val catatanTambahan = "Catatan Tambahan (Opsional)"
    override val catatanHint = "Catatan khusus pengiriman..."
    override val daftarMenuMakanan = "Daftar Makanan & Harga Khusus Lapak"
    override val tambahMenuSetoran = "Tambah Menu Lain"
    override val pilihMenu = "Pilih Makanan"
    override val jumlahKirim = "Jumlah Dikirim"
    override val hargaSatuan = "Harga Jual"
    override val totalMakananDikirim = "Total Makanan Dikirim"
    override val simpanSetoran = "Simpan Setoran"
    override val updateSetoran = "Perbarui Setoran"
    override val setoranBerhasilDisimpan = "Setoran berhasil disimpan!"
    override val statusLiburBerhasilDicatat = "Status lapak libur berhasil dicatat"
    override val setoranBerhasilDihapus = "Setoran berhasil dihapus"
    override val setoranValidasiError = "Harap pilih lapak dan masukkan minimal 1 menu dengan jumlah > 0"
    override val listSetoranTitle = "Daftar Setoran Tersimpan"
    override val lapakWajibDipilih = "Harap pilih lapak tujuan terlebih dahulu!"
    override val hargaBelumDitentukan = "Harga menu belum diatur untuk lapak ini! Masukkan harga sebelum menyimpan."

    override val inputHasilPenjualan = "Input Hasil Penjualan"
    override val pilihSetoranUntukPenjualan = "Pilih Setoran untuk Input Penjualan"
    override val pilihTokoLapakPenjualan = "Pilih Toko / Lapak Penjualan:"
    override val belumAdaSetoranSingkat = "Belum ada setoran"
    override val sudahDiUpdate = "Sudah di-update"
    override val pilihTanggalSetoran = "Pilih Tanggal Setoran:"
    override val belumAdaSetoranUntukLapakTemplate = "Belum ada setoran tercatat untuk %s."
    override val tokoIniFallback = "lapak ini"
    override val lapakSedangLibur = "Lapak Sedang Libur"
    override val lapakLiburSalesDescTemplate = "%s tercatat libur pada tanggal %s.\nTidak ada makanan yang dikirim atau tagihan penjualan yang perlu diinput."
    override val catatanPrefix = "Catatan:"
    override val tagihanLabel = "Tagihan"
    override val totalSisaLabel = "Total Sisa"
    override val semuaLayak = "Semua Layak"
    override val semuaRusak = "Semua Rusak"
    override val semuaKonsumsi = "Semua Konsumsi"
    override val ringkasanTerjualSisaTemplate = "Terjual: %d makanan • Sisa: %d makanan"
    override val peringatanKondisiBelumLengkap = "Peringatan: Kategori kondisi sisa makanan belum lengkap."
    override val dialogJumlahTerjualTitle = "Jumlah Terjual"
    override val dialogTotalDikirimTemplate = "Total Dikirim: %d %s"
    override val dialogInputTerjualLabelTemplate = "Jumlah Terjual (0 - %d)"
    override val sisaOtomatis = "Sisa otomatis dihitung dari (Dikirim - Terjual)"
    override val terjual = "Terjual"
    override val dikirim = "Dikirim"
    override val sisa = "Sisa"
    override val kondisiSisaMakanan = "Kondisi Sisa Makanan"
    override val layakJual = "Layak Jual Kembali"
    override val rusakTidakLayak = "Rusak / Tidak Layak"
    override val konsumsiSendiri = "Konsumsi Sendiri"
    override val statusAlokasiSisaLengkap = "Lengkap"
    override val statusAlokasiSisaBelumLengkap = "Belum Lengkap"
    override val totalTagihanLapak = "Total Tagihan Lapak"
    override val tagihanDihitungDariTerjual = "Tagihan hanya dihitung dari makanan yang terjual × harga khusus lapak"
    override val simpanHasilPenjualan = "Simpan Hasil Penjualan"
    override val penjualanBerhasilDisimpan = "Hasil penjualan berhasil disimpan!"
    override val validasiTerjualMelebihiKirim = "Jumlah terjual tidak boleh melebihi jumlah yang dikirim!"
    override val alokasikanSemua = "Alokasikan"
    override val ketukLapakSetoran = "Ketuk kartu lapak untuk mencatat produk setoran"
    override val ketukLapakPenjualan = "Ketuk kartu lapak untuk input hasil penjualan"
    override val daftarLapakSetoran = "Pilih Kartu Lapak"
    override val siapDisetor = "Ketuk untuk catat setoran"
    override val sudahSetorTanggalIniTemplate = "Tercatat: %d item dikirim"
    override val draftDipilihTemplate = "Draft: %d item dipilih"
    override val perluInputPenjualan = "Belum input penjualan"

    override val catatPembayaran = "Catat Pembayaran Lapak"
    override val catatBayarSingkat = "Catat Bayar"
    override val inputPenjualanSingkat = "Input Penjualan"
    override val riwayatPembayaran = "Riwayat Pembayaran"
    override val belumAdaPembayaran = "Belum ada pembayaran yang dicatat."
    override val uangDiterima = "Jumlah Pembayaran"
    override val metodePembayaran = "Metode"
    override val metodePrefix = "Metode:"
    override val tunai = "Tunai"
    override val transfer = "Transfer"
    override val qris = "QRIS"
    override val simpanPembayaran = "Simpan Pembayaran"
    override val pembayaranSusulan = "Tambah Pembayaran Susulan"
    override val pembayaranLunas = "Semua tagihan telah lunas"
    override val statusLunas = "Lunas"
    override val statusBelumLunas = "Belum Lunas"
    override val statusDibayarSebagian = "Dibayar Sebagian"
    override val pembayaranBerhasilDisimpan = "Pembayaran berhasil disimpan!"
    override val tidakAdaTransaksiDipilih = "Tidak ada data transaksi dipilih."
    override val lapakLiburDetailDesc = "Tidak ada setoran makanan atau tagihan pada transaksi ini."
    override val hargaPrefix = "Harga:"
    override val kondisiPrefix = "Kondisi:"
    override val layakSingkat = "Layak"
    override val rusakSingkat = "Rusak"
    override val konsumsiSingkat = "Konsumsi"
    override val hapusPembayaran = "Hapus Pembayaran"
    override val sisaTagihanPrefix = "Sisa Tagihan:"
    override val catatanLabel = "Catatan"
    override val catatanBayarHint = "Misal: Setoran sore lunas"

    override val tabRiwayat = "Riwayat Transaksi"
    override val tabLaporan = "Laporan Usaha"
    override val filterSemua = "Semua"
    override val filterHariIni = "Hari Ini"
    override val filterMingguIni = "7 Hari Terakhir"
    override val filterBulanIni = "Bulan Ini"
    override val cariLapak = "Cari berdasarkan nama lapak..."
    override val belumAdaRiwayatTransaksi = "Belum Ada Riwayat Transaksi"
    override val laporanPrefix = "Laporan:"
    override val transaksiTerfilterTemplate = "%d transaksi terfilter"
    override val kirimSingkat = "Kirim"
    override val jualSingkat = "Jual"
    override val dibayarPrefix = "Dibayar:"
    override val detailLabel = "Detail"
    override val lapakLiburHistoryNoDeposit = "Lapak Libur (Tidak ada setoran makanan)"
    override val csvHeader = "Tanggal,Lapak,Total Dikirim,Total Terjual,Total Sisa,Total Tagihan,Total Dibayar,Status\n"
    override val detailTransaksi = "Detail Transaksi"
    override val rincianMenu = "Rincian Makanan"
    override val hapusTransaksi = "Hapus Transaksi"
    override val editTransaksi = "Edit Setoran/Penjualan"
    override val konfirmasiHapusTransaksi = "Hapus Transaksi Ini?"
    override val konfirmasiHapusDesc = "Data setoran, penjualan, dan pembayaran untuk transaksi ini akan dihapus secara permanen."
    override val batal = "Batal"
    override val hapus = "Hapus"
    override val simpan = "Simpan"
    override val tutup = "Tutup"
    override val eksporCsv = "Ekspor CSV"
    override val bagikanLaporan = "Bagikan Laporan"
    override val menuPalingBanyakSisa = "Menu Paling Banyak Sisa"
    override val makananRusak = "Makanan Rusak / Dibuang"
    override val grafikPenjualan = "Tren Penjualan (Omzet)"
    override val semuaLapak = "Semua Lapak"
    override val laporanPerLapak = "Rincian per Lapak"
    override val omzetPerLapak = "Omzet per Lapak"
    override val menuTerlarisPerLapak = "Menu Terlaris Lapak"

    override val manajemenMenu = "Daftar Menu Makanan"
    override val tabDaftarMenu = "Daftar Menu"
    override val tabDaftarLapak = "Daftar Lapak"
    override val menuMakananJudul = "Menu Makanan"
    override val jenisMenuTerdaftarTemplate = "%d jenis menu terdaftar"
    override val informasiMenu = "Informasi Menu"
    override val informasiMenuDesc = "Setiap menu dapat ditambahkan foto, HPP (modal), harga standar, serta harga jual khusus untuk masing-masing lapak."
    override val belumAdaMenuMakanan = "Belum Ada Menu Makanan"
    override val belumAdaMenuMakananDesc = "Silakan klik tombol 'Tambah Menu' di bawah untuk menambahkan menu makanan Anda."
    override val menuAktif = "Menu Aktif"
    override val hppModal = "HPP (Modal)"
    override val hargaStandar = "Harga Standar"
    override val hargaStandarBerlakuTemplate = "Harga standar (%s) berlaku di semua lapak."
    override val hargaKhususDiLapakLabel = "Harga Khusus di Lapak:"
    override val daftarLapakDanHarga = "Daftar Lapak & Harga"
    override val lapakTerdaftarTemplate = "%d lapak terdaftar"
    override val informasiHargaLapak = "Informasi Harga Lapak"
    override val informasiHargaLapakDesc = "Atur harga jual produk untuk setiap lapak di bawah ini. Saat Anda memilih lapak di Setoran, harga jual produk akan otomatis mengikuti harga lapak yang sudah diatur di sini."
    override val belumAdaLapakTerdaftarJudul = "Belum Ada Lapak Terdaftar"
    override val belumAdaLapakTerdaftarDesc = "Klik tombol 'Tambah Lapak' di bawah untuk membuat lapak jualan pertama Anda."
    override val statusLapakLabel = "Status Lapak:"
    override val hargaProdukDiLapakTemplate = "Harga Produk di %s:"
    override val hargaOtomatisSaatSetoran = "Harga di bawah otomatis digunakan saat setoran lapak ini"
    override val belumAdaMenuAktifUntukLapak = "Belum ada menu makanan aktif. Tambahkan menu di tab Daftar Menu terlebih dahulu."
    override val belumDiisi = "Belum diisi"
    override val isiHppDanHarga = "Isi HPP & Harga"
    override val tambahProdukKeLapak = "Tambah Produk ke Lapak"
    override val produkDisetorLapakLabel = "Produk yang Disetor ke Lapak:"
    override val belumAdaProdukDiLapak = "Belum ada produk dipilih untuk lapak ini. Ketuk + Tambah Produk di bawah."
    override val pilihProdukDisetor = "Pilih Produk yang Disetor ke Lapak:"
    override val produkUnitTemplate = "%d produk"
    override val hapusDariLapak = "Hapus produk dari lapak"
    override val hargaDiLapakKosongHint = "%s (harga belum diisi)"
    override val labaPrefix = "Laba:"
    override val modalHppPrefix = "Modal (HPP):"
    override val fotoLapakOpsional = "Foto Lapak (Opsional)"
    override val fotoMenuMakanan = "Foto Menu Makanan"
    override val pilihFoto = "Pilih Foto"
    override val gantiFoto = "Ganti"
    override val contohLapakHint = "Contoh: Lapak A, Lapak Simpang"
    override val lokasiJalanLapakHint = "Lokasi / Jalan lapak..."
    override val catatanLapakOpsional = "Catatan Lapak (Opsional)"
    override val catatanLapakHint = "Nama penjaga, jam buka, dll..."
    override val aturHargaJualLapakIni = "Atur Harga Jual Produk di Lapak Ini:"
    override val standarPrefix = "Standar:"
    override val editMenuMakanan = "Edit Menu Makanan"
    override val contohMenuHint = "Contoh: Burger Daging, Risol Rogut"
    override val contohSatuanHint = "pcs / porsi / bungkus / cup"
    override val hppModalPerPorsi = "HPP (Modal per Porsi)"
    override val contohHppHint = "Contoh: 5.000"
    override val hargaJualStandar = "Harga Jual Standar"
    override val contohHargaStandarHint = "Contoh: 10.000"
    override val hargaJualMasingLapak = "Harga Jual di Masing-masing Lapak:"
    override val aturHargaBerbedaDesc = "Atur harga jual berbeda untuk setiap lapak"
    override val aturSingkat = "Atur"
    override val statusPrefix = "Status:"
    override val editSingkat = "Edit"
    override val infoAturHargaNotice = "Pilih menu makanan, kemudian atur harga jual khusus untuk masing-masing lapak."
    override val hargaUntukMenuTemplate = "Harga untuk %s (Harga Standar: %s / %s)"
    override val tambahMenu = "Tambah Menu Baru"
    override val tambahMenuPendek = "Tambah Menu"
    override val editMenu = "Edit Menu"
    override val hapusMenu = "Hapus Menu"
    override val konfirmasiHapusMenu = "Hapus menu ini dari daftar?"
    override val namaMenu = "Nama Makanan"
    override val namaMenuHint = "Misal: Burger, Sandwich, dll."
    override val hargaJual = "Harga Dasar (Rp)"
    override val satuan = "Satuan"
    override val statusMenu = "Status Menu"
    override val aktif = "Aktif"
    override val nonaktif = "Nonaktif"
    override val snapshotPriceNotice = "Harga transaksi lama tetap tersimpan aman (snapshot)."
    override val menuKosong = "Belum ada menu makanan. Tambahkan menu pertama Anda!"
    override val hargaKhususLapak = "Atur Harga per Lapak"
    override val aturHargaPerLapak = "Pengaturan Harga Khusus Lapak"

    override val manajemenLapak = "Daftar Lapak"
    override val tambahLapak = "Tambah Lapak Baru"
    override val tambahLapakPendek = "Tambah Lapak"
    override val editLapak = "Edit Lapak"
    override val hapusLapak = "Hapus Lapak"
    override val konfirmasiHapusLapak = "Hapus lapak ini dari daftar?"
    override val namaLapakLabel = "Nama Lapak"
    override val alamatLapak = "Alamat / Catatan Lokasi (Opsional)"
    override val pilihLapak = "Pilih Lapak Tujuan"
    override val lapakKosong = "Belum ada lapak terdaftar. Tambahkan lapak baru!"

    override val judulPengaturan = "Pengaturan"
    override val temaDanBahasa = "Tema & Bahasa"
    override val temaDanBahasaDesc = "Sesuaikan tampilan layar dan bahasa aplikasi"
    override val pilihanBahasa = "Bahasa Aplikasi"
    override val temaTampilan = "Tema Tampilan"
    override val temaTerang = "Terang (Light)"
    override val temaGelap = "Gelap (Dark)"
    override val temaTerangSingkat = "Terang"
    override val temaGelapSingkat = "Gelap"
    override val backupDanPemulihan = "Backup & Pemulihan"
    override val backupDanPemulihanDesc = "Simpan data ke Google Drive atau pulihkan cadangan"
    override val terakhirBackupPrefix = "Terakhir:"
    override val belumPernahDicadangkan = "Belum pernah dicadangkan"
    override val backupKeGoogleDrive = "Backup ke Google Drive"
    override val bagikanBackup = "Bagikan"
    override val pemulihanData = "Pemulihan Data"
    override val kirimSimpanBackupChooser = "Kirim / Simpan Backup ke Google Drive"
    override val konfirmasiPulihkanJudul = "Konfirmasi Pulihkan Data"
    override val konfirmasiPulihkanDesc = "Apakah Anda yakin ingin memulihkan data dari file backup ini? Data transaksi, lapak, dan menu saat ini akan diperbarui sesuai isi backup."
    override val pulihkanSekarang = "Pulihkan Sekarang"
    override val backupBerhasilDisimpanJudul = "Backup Berhasil Disimpan"
    override val backupBerhasilDisimpanDesc = "File cadangan data Catat Jualan telah berhasil dibuat dan disimpan. Anda dapat menyimpannya di Google Drive atau memulihkannya kapan saja."
    override val selesai = "Selesai"
    override val tutorialSingkat = "Tutorial Singkat"
    override val tutorialSingkatDesc = "Panduan cepat cara menggunakan aplikasi ini"
    override val tutorialHeaderTitle = "Panduan Cepat Catat Jualan"
    override val tutorialHeaderSubtitle = "Ikuti 5 langkah mudah berikut untuk mencatat operasional jualan harian Anda secara rapi."
    override val tutorialStep1Title = "1. Tambah Menu & Daftar Lapak"
    override val tutorialStep1Desc = "Buka tab Menu di bagian bawah. Tambahkan produk makanan lengkap dengan HPP (modal) dan harga jual standar. Lalu buka tab Daftar Lapak untuk menambah lapak dan mengatur harga jual khusus per lapak."
    override val tutorialStep2Title = "2. Catat Setoran Pagi / Harian"
    override val tutorialStep2Desc = "Masuk ke tab Setoran, pilih tanggal dan lapak tujuan, lalu atur jumlah makanan yang dikirim menggunakan tombol minus (-) dan plus (+). Jika lapak tutup, pilih mode Lapak Libur."
    override val tutorialStep3Title = "3. Input Hasil Penjualan & Sisa"
    override val tutorialStep3Desc = "Setelah jualan selesai, buka tab Penjualan. Ketuk kartu lapak lalu masukkan jumlah produk terjual. Sisa dan total tagihan akan dihitung otomatis."
    override val tutorialStep4Title = "4. Catat Pembayaran & Cek Laporan"
    override val tutorialStep4Desc = "Buka tab Riwayat untuk melihat semua transaksi atau Laporan Usaha per lapak. Ketuk salah satu transaksi untuk mencatat pembayaran (Tunai, Transfer, atau QRIS) hingga status menjadi Lunas."
    override val tutorialStep5Title = "5. Backup & Pulihkan Data"
    override val tutorialStep5Desc = "Buka Pengaturan → Backup & Pemulihan secara berkala untuk mencadangkan data ke Google Drive agar data aman saat ganti HP atau reinstall aplikasi."
    override val tutorialTipsTitle = "Tips Praktis"
    override val tutorialTipsDesc = "Anda bisa mengubah nama usaha, ikon kuliner, dan warna tema profil usaha pada kartu paling atas di halaman Pengaturan."
    override val resetData = "Muat Data Multi-Lapak"
    override val resetDataDesc = "Isi database dengan data contoh Lapak A, B, C dengan harga berbeda untuk mencoba alur."
    override val konfirmasiReset = "Muat data contoh multi-lapak?"
    override val dataKembaliKeAwal = "Data multi-lapak berhasil disiapkan!"
    override val tentangCatatJualan = "Tentang Catat Jualan"
    override val deskripsiAplikasi = "Catat Jualan adalah aplikasi sederhana untuk membantu pemilik usaha kuliner mencatat makanan yang dikirim ke berbagai lapak, harga khusus tiap lapak, hasil penjualan, sisa makanan, omzet, dan pembayaran harian secara praktis dan terorganisir."
    override val versiAplikasi = "Versi 1.1.0 (Multi-Lapak)"
    override val namaPengembang = "Developer: Rafline Dev"
    override val developerRafline = "Rafline Dev"
    override val madeWithCare = "Made with care by Rafline Dev."
    override val kembali = "Kembali"
    override val versiTrialLabel = "Versi Trial (30 Menit)"
    override val fullVersionLabel = "Full Version"
    override val statusTrialBadge = "Status: Versi Trial (Akses 30 Menit)"
    override val statusFullBadge = "Status: Full Version (Akses Penuh)"
    override val kontakPrefix = "Kontak:"
    override val batasTrialAboutDesc = "Batas Trial: Akses 30 menit, maksimal 2 lapak, dan 2 produk.\nUntuk upgrade ke Full Version, silakan hubungi email di atas."
    override val versiPenuhAboutDesc = "Versi Penuh: Akses permanen tanpa batas waktu, lapak, atau produk."
    override val splashTagline = "Manajemen Penjualan & Setoran Kuliner"

    override val trialLimitTitleTemplate = "Batas Versi Trial (%s)"
    override val trialLimitDescTemplate = "Versi Trial dibatasi maksimal %s. Untuk menambah tanpa batas dan membuka akses permanen, silakan upgrade ke Full Version dengan menghubungi pengembang:"
    override val hubungiViaEmail = "Hubungi via Email"
    override val kirimEmailVia = "Kirim Email..."
    override val trialExpiredTitle = "Masa Uji Coba Selesai (30 Menit)"
    override val trialExpiredSubtitle = "Batas Waktu Versi Trial Telah Berakhir"
    override val trialExpiredDescTemplate = "Waktu uji coba aplikasi Catat Jualan telah selesai (30 menit). Untuk terus menggunakan aplikasi dan membuka akses penuh tanpa batas waktu, silakan upgrade ke Full Version dengan menghubungi email pengembang: %s"
    override val dapatkanFullVersion = "Dapatkan Full Version:"
    override val salinAlamatEmail = "Salin Alamat Email"
    override val emailDisalinPrefix = "Email disalin:"
    override val silakanHubungiPrefix = "Silakan hubungi:"
    override val msgLapakDitambahkan = "Lapak %s berhasil ditambahkan"
    override val msgLapakDiperbarui = "Lapak %s berhasil diperbarui"
    override val msgLapakDihapus = "Lapak dihapus"
    override val msgHargaDisimpan = "Harga berhasil disimpan"
    override val msgMenuDitambahkan = "Menu %s berhasil ditambahkan"
    override val msgMenuDiperbarui = "Menu %s berhasil diperbarui"
    override val msgMenuDihapus = "Menu dihapus"
    override val msgBackupDisimpan = "Backup data berhasil disimpan"
    override val msgRestoreBerhasil = "Data berhasil dipulihkan dari backup"
    override val msgRestoreGagal = "Gagal memulihkan data: Format file tidak valid"
    override val msgTrialMaxLapakTemplate = "Batas Trial: Maksimal 2 Lapak. Hubungi %s untuk Full Version."
    override val msgTrialMaxProdukTemplate = "Batas Trial: Maksimal 2 Produk. Hubungi %s untuk Full Version."

    override val profilUsaha = "Profil Usaha"
    override val ketukUntukEditProfil = "Ketuk untuk edit profil usaha"
    override val editProfilUsaha = "Edit Profil Usaha"
    override val pratinjauLangsung = "Pratinjau langsung tampilan profil & header"
    override val namaUsahaLabel = "Nama Usaha"
    override val namaUsahaHint = "Misal: Dapur Bu Ani, Catat Jualan..."
    override val taglineUsahaLabel = "Tagline / Keterangan Singkat (Opsional)"
    override val taglineUsahaHint = "Misal: Kuliner & Jajanan Rumahan"
    override val taglinePreviewPlaceholder = "Usaha Kuliner & Setoran Harian"
    override val pilihIkonUsaha = "Pilih Ikon Usaha Kuliner"
    override val pilihWarnaIkon = "Warna Latar Ikon"
    override val simpanProfil = "Simpan Profil"
    override val profilBerhasilDisimpan = "Profil usaha berhasil disimpan!"
    override val ketukUntukGantiTema = "Ketuk untuk beralih tampilan"
    override val bahasaIndonesiaDesc = "Tampilan antarmuka Bahasa Indonesia"
    override val bahasaEnglishDesc = "Tampilan antarmuka Bahasa Inggris"

    override val authSubtitle = "Masuk dengan akun Google untuk mulai mencatat usaha kuliner Anda"
    override val authTabMasuk = "Masuk"
    override val authTabDaftar = "Aktivasi Baru"
    override val authMasukDenganGoogle = "Masuk dengan Akun Google"
    override val authDaftarDanAktifkan = "Daftar & Aktifkan dengan Google"
    override val authAktifkanAkunSekarang = "Aktifkan Kode Lisensi"
    override val authNamaUsahaLabel = "Nama Usaha / Pemilik"
    override val authNamaUsahaHint = "Misal: Dapur Bu Ani"
    override val authKodeAktivasiLabel = "Kode Aktivasi Pembelian"
    override val authKodeAktivasiHint = "APP-XXXX-XXXX"
    override val authBeliKodeAktivasi = "Beli Kode Aktivasi / Hubungi Admin"
    override val authInfoGoogleSignIn = "Masuk dengan akun Google untuk menyimpan dan menyinkronkan data menu, lapak, serta transaksi usaha Anda secara otomatis di cloud."
    override val authInfoAktivasiDibutuhkan = "Akun Google Anda belum memiliki lisensi aktif. Masukkan Nama Usaha dan Kode Aktivasi sekali pakai di bawah ini."
    override val authAkunTerhubungPrefix = "Akun Google:"
    override val authGantiAkunGoogle = "Ganti Akun Google"
    override val authErrorInvalidCode = "Kode aktivasi tidak valid atau sudah pernah digunakan."
    override val authErrorDeviceMismatch = "Akun ini sudah terhubung dengan perangkat lain. Satu akun hanya dapat digunakan di 1 HP."
    override val authErrorAccountDisabled = "Akun ini sedang dinonaktifkan. Silakan hubungi Admin."
    override val authErrorBusinessNameRequired = "Harap masukkan Nama Usaha / Pemilik."
    override val authErrorCodeRequired = "Harap masukkan Kode Aktivasi Pembelian."
    override val authMemverifikasiSesi = "Memuat akun & menyinkronkan data..."
    override val authAktivasiBerhasil = "Aktivasi berhasil! Selamat datang di Catat Jualan."
    override val authWhatsappPrefill = "Halo Admin, saya ingin membeli Kode Aktivasi untuk aplikasi Catat Jualan."

    override val akunDanLisensi = "Akun Google & Cloud"
    override val akunTerhubungLabel = "Akun Aktif"
    override val kodeLisensiLabel = "Kode Lisensi"
    override val perangkatTerikatLabel = "ID Perangkat"
    override val keluarAkun = "Keluar Akun"
    override val konfirmasiKeluarJudul = "Keluar dari Akun?"
    override val konfirmasiKeluarDesc = "Data usaha Anda tersimpan aman di cloud dan akan otomatis muncul kembali saat masuk dengan akun Google ini."
    override val keluarSekarang = "Keluar"

    override val pengeluaranOperasionalDanModal = "Pengeluaran & Modal"
    override val pengeluaranOperasionalDanModalDesc = "Catat biaya operasional harian & modal bahan"
    override val tambahPengeluaran = "Catat Pengeluaran"
    override val kategoriPengeluaran = "Kategori Pengeluaran"
    override val kategoriOperasional = "Biaya Operasional"
    override val kategoriModal = "Modal Bahan Baku"
    override val judulPengeluaran = "Keperluan / Nama Pengeluaran"
    override val judulPengeluaranHint = "Misal: Gas 3kg, minyak goreng, plastik"
    override val nominalPengeluaran = "Nominal (Rp)"
    override val tanggalPengeluaran = "Tanggal Pengeluaran"
    override val totalPengeluaranLabel = "Total Pengeluaran"
    override val totalBiayaOperasionalLabel = "Operasional"
    override val totalModalBahanLabel = "Modal Bahan"
    override val belumAdaPengeluaran = "Belum ada catatan pengeluaran untuk periode ini"
    override val msgPengeluaranDitambahkan = "Pengeluaran \"%s\" berhasil dicatat"
    override val msgPengeluaranDihapus = "Catatan pengeluaran dihapus"
    override val konfirmasiHapusPengeluaran = "Hapus catatan pengeluaran ini?"
    override val hppTerjualLabel = "HPP Terjual"
    override val labaKotorLabel = "Laba Kotor"
    override val labaBersihLabel = "Laba Bersih"
    override val rumusLabaBersihHint = "Omzet − HPP Terjual − Pengeluaran Operasional & Modal"

    override val unduhDanBagikan = "Unduh & Bagikan"
    override val pilihFormatLaporan = "Unduh & Bagikan Laporan"
    override val pilihFormatLaporanDesc = "Pilih format PDF, Excel (.xlsx), atau Gambar (.png) untuk disimpan atau dibagikan via WhatsApp"
    override val formatPdfJudul = "Dokumen PDF (.pdf)"
    override val formatPdfDesc = "Rapi & siap cetak lengkap dengan rincian laba bersih"
    override val formatExcelJudul = "Spreadsheet Excel (.xlsx)"
    override val formatExcelDesc = "Multi-sheet: Ringkasan, Transaksi, Pengeluaran"
    override val formatGambarJudul = "Gambar Ringkasan (.png)"
    override val formatGambarDesc = "Kartu visual ringkas siap kirim ke WhatsApp"
    override val simpanKePerangkat = "Simpan"
    override val bagikanSekarang = "Bagikan"
    override val laporanTersimpanPrefix = "Laporan tersimpan:"
    override val gagalMembuatLaporan = "Gagal membuat file laporan"
}

private object EnglishStrings : AppStrings {
    override val appName = "Catat Jualan"
    override val beranda = "Home"
    override val setoran = "Deposits"
    override val penjualan = "Sales"
    override val riwayat = "History"
    override val menu = "Menu"
    override val lapak = "Stalls"
    override val pengaturan = "Settings"
    override val tentangAplikasi = "About App"

    override val summaryTitle = "Business Summary"
    override val totalLapakDikirim = "Stalls Sent"
    override val lapakUnit = "Stalls"
    override val totalHpp = "Total COGS"
    override val totalDikirim = "Sent"
    override val totalTerjual = "Sold"
    override val totalSisa = "Remaining"
    override val totalOmzet = "Revenue"
    override val totalUangDiterima = "Received"
    override val sisaTagihanLapak = "Unpaid Bill"
    override val sisaPiutang = "Receivables"
    override val judulRiwayatDanLaporan = "History & Reports"

    override val setoranHariIni = "Today's Deposits"
    override val belumAdaSetoranHariIni = "No deposits recorded for this date"
    override val buatSetoranPertama = "Record New Deposit"
    override val statusPembayaran = "Payment Status"
    override val menuTerlaris = "Best Selling Food"
    override val belumAdaPenjualan = "No sales recorded yet"
    override val aktivitasTerakhir = "Recent Activity"
    override val tidakAdaAktivitas = "No transaction activity yet"
    override val hariIni = "Today"
    override val setoranLapakDefault = "Stall Deposit"
    override val liburBadge = "Closed"
    override val lapakLiburLabel = "Stall Closed"
    override val lapakLiburNoDelivery = "Stall Closed • No food deliveries"
    override val itemUnit = "items"

    override val catatSetoran = "Record Stall Deposit"
    override val formSetoranSubtitle = "Select destination stall and food delivered today"
    override val tanggalSetoran = "Deposit Date"
    override val namaLapak = "Destination Stall"
    override val namaLapakHint = "Choose destination stall..."
    override val pilihLapakTujuanLabel = "Destination Stall (Select Stall):"
    override val belumAdaLapakTerdaftar = "No stalls registered yet."
    override val pilihanAktivitasHariIni = "Today's Activity Mode:"
    override val setorMakanan = "Deliver Food"
    override val pencatatanLapakLibur = "Record Stall Holiday"
    override val lapakTerpilih = "Selected stall"
    override val lapakLiburDescTemplate = "Stall \"%s\" will be marked CLOSED on %s.\nNo food items are delivered today."
    override val alasanLiburLabel = "Holiday Reason / Notes (Optional)"
    override val alasanLiburHint = "E.g., Stall closed, renovation, holiday"
    override val simpanStatusLibur = "Save Stall Closed Status"
    override val jenisMakananDipilihTemplate = "%d food items selected"
    override val masukkanHargaLapak = "Enter stall price:"
    override val itemDikirimTemplate = "%d items sent"
    override val catatanTambahan = "Additional Notes (Optional)"
    override val catatanHint = "Delivery notes..."
    override val daftarMenuMakanan = "Food Items & Stall Specific Prices"
    override val tambahMenuSetoran = "Add Another Menu Item"
    override val pilihMenu = "Select Food"
    override val jumlahKirim = "Quantity Sent"
    override val hargaSatuan = "Selling Price"
    override val totalMakananDikirim = "Total Items Sent"
    override val simpanSetoran = "Save Deposit"
    override val updateSetoran = "Update Deposit"
    override val setoranBerhasilDisimpan = "Deposit saved successfully!"
    override val statusLiburBerhasilDicatat = "Stall closed status saved!"
    override val setoranBerhasilDihapus = "Deposit deleted successfully"
    override val setoranValidasiError = "Please select a stall and at least 1 food item with quantity > 0"
    override val listSetoranTitle = "Saved Deposit Records"
    override val lapakWajibDipilih = "Please select destination stall first!"
    override val hargaBelumDitentukan = "Menu price is not set for this stall! Please set price before saving."

    override val inputHasilPenjualan = "Enter Sales Results"
    override val pilihSetoranUntukPenjualan = "Select Deposit to Record Sales"
    override val pilihTokoLapakPenjualan = "Select Shop / Stall:"
    override val belumAdaSetoranSingkat = "No deposits yet"
    override val sudahDiUpdate = "Updated"
    override val pilihTanggalSetoran = "Select Deposit Date:"
    override val belumAdaSetoranUntukLapakTemplate = "No deposits recorded yet for %s."
    override val tokoIniFallback = "this stall"
    override val lapakSedangLibur = "Stall Is Closed"
    override val lapakLiburSalesDescTemplate = "%s was marked closed on %s.\nNo food items delivered or sales bills to record."
    override val catatanPrefix = "Notes:"
    override val tagihanLabel = "Bill"
    override val totalSisaLabel = "Total Remaining"
    override val semuaLayak = "All Resaleable"
    override val semuaRusak = "All Damaged"
    override val semuaKonsumsi = "All Self-Use"
    override val ringkasanTerjualSisaTemplate = "Sold: %d items • Remaining: %d items"
    override val peringatanKondisiBelumLengkap = "Warning: Remaining food condition allocation is incomplete."
    override val dialogJumlahTerjualTitle = "Quantity Sold"
    override val dialogTotalDikirimTemplate = "Total Sent: %d %s"
    override val dialogInputTerjualLabelTemplate = "Quantity Sold (0 - %d)"
    override val sisaOtomatis = "Remaining is automatically calculated (Sent - Sold)"
    override val terjual = "Sold"
    override val dikirim = "Sent"
    override val sisa = "Remaining"
    override val kondisiSisaMakanan = "Remaining Food Condition"
    override val layakJual = "Resaleable"
    override val rusakTidakLayak = "Damaged / Expired"
    override val konsumsiSendiri = "Self Consumption"
    override val statusAlokasiSisaLengkap = "Complete"
    override val statusAlokasiSisaBelumLengkap = "Incomplete"
    override val totalTagihanLapak = "Total Stall Bill"
    override val tagihanDihitungDariTerjual = "Bill is calculated only from food sold × stall specific price"
    override val simpanHasilPenjualan = "Save Sales Results"
    override val penjualanBerhasilDisimpan = "Sales results saved successfully!"
    override val validasiTerjualMelebihiKirim = "Sold quantity cannot exceed sent quantity!"
    override val alokasikanSemua = "Allocate"
    override val ketukLapakSetoran = "Tap a stall card to record delivered products"
    override val ketukLapakPenjualan = "Tap a stall card to enter sales results"
    override val daftarLapakSetoran = "Select a Stall Card"
    override val siapDisetor = "Tap to record deposit"
    override val sudahSetorTanggalIniTemplate = "Recorded: %d items sent"
    override val draftDipilihTemplate = "Draft: %d items selected"
    override val perluInputPenjualan = "Sales input needed"

    override val catatPembayaran = "Record Stall Payment"
    override val catatBayarSingkat = "Add Payment"
    override val inputPenjualanSingkat = "Enter Sales"
    override val riwayatPembayaran = "Payment History"
    override val belumAdaPembayaran = "No payments recorded yet."
    override val uangDiterima = "Payment Amount"
    override val metodePembayaran = "Method"
    override val metodePrefix = "Method:"
    override val tunai = "Cash"
    override val transfer = "Bank Transfer"
    override val qris = "QRIS"
    override val simpanPembayaran = "Save Payment"
    override val pembayaranSusulan = "Add Follow-up Payment"
    override val pembayaranLunas = "All bills fully settled"
    override val statusLunas = "Paid in Full"
    override val statusBelumLunas = "Unpaid"
    override val statusDibayarSebagian = "Partially Paid"
    override val pembayaranBerhasilDisimpan = "Payment saved successfully!"
    override val tidakAdaTransaksiDipilih = "No transaction selected."
    override val lapakLiburDetailDesc = "No food deliveries or bills for this transaction."
    override val hargaPrefix = "Price:"
    override val kondisiPrefix = "Condition:"
    override val layakSingkat = "Resaleable"
    override val rusakSingkat = "Damaged"
    override val konsumsiSingkat = "Self-Use"
    override val hapusPembayaran = "Delete Payment"
    override val sisaTagihanPrefix = "Remaining Bill:"
    override val catatanLabel = "Notes"
    override val catatanBayarHint = "E.g., Afternoon settlement paid in full"

    override val tabRiwayat = "Transaction History"
    override val tabLaporan = "Business Reports"
    override val filterSemua = "All"
    override val filterHariIni = "Today"
    override val filterMingguIni = "Last 7 Days"
    override val filterBulanIni = "This Month"
    override val cariLapak = "Search by stall name..."
    override val belumAdaRiwayatTransaksi = "No Transaction History Yet"
    override val laporanPrefix = "Report:"
    override val transaksiTerfilterTemplate = "%d filtered transactions"
    override val kirimSingkat = "Sent"
    override val jualSingkat = "Sold"
    override val dibayarPrefix = "Paid:"
    override val detailLabel = "Details"
    override val lapakLiburHistoryNoDeposit = "Stall Closed (No food deposit)"
    override val csvHeader = "Date,Stall,Total Sent,Total Sold,Total Remaining,Total Bill,Total Paid,Status\n"
    override val detailTransaksi = "Transaction Detail"
    override val rincianMenu = "Food Item Details"
    override val hapusTransaksi = "Delete Transaction"
    override val editTransaksi = "Edit Deposit/Sales"
    override val konfirmasiHapusTransaksi = "Delete This Transaction?"
    override val konfirmasiHapusDesc = "All deposit, sales, and payment records for this transaction will be permanently removed."
    override val batal = "Cancel"
    override val hapus = "Delete"
    override val simpan = "Save"
    override val tutup = "Close"
    override val eksporCsv = "Export CSV"
    override val bagikanLaporan = "Share Report"
    override val menuPalingBanyakSisa = "Most Leftover Items"
    override val makananRusak = "Damaged / Discarded Food"
    override val grafikPenjualan = "Sales Trend (Revenue)"
    override val semuaLapak = "All Stalls"
    override val laporanPerLapak = "Per-Stall Breakdown"
    override val omzetPerLapak = "Revenue by Stall"
    override val menuTerlarisPerLapak = "Top Menu per Stall"

    override val manajemenMenu = "Food Menu List"
    override val tabDaftarMenu = "Menu List"
    override val tabDaftarLapak = "Stall List"
    override val menuMakananJudul = "Food Menu"
    override val jenisMenuTerdaftarTemplate = "%d menu items registered"
    override val informasiMenu = "Menu Information"
    override val informasiMenuDesc = "Each menu item supports a photo, unit cost (COGS), base price, and custom selling prices for each stall."
    override val belumAdaMenuMakanan = "No Food Menu Yet"
    override val belumAdaMenuMakananDesc = "Tap the 'Add Menu' button below to add your first food item."
    override val menuAktif = "Active Menu"
    override val hppModal = "Cost (COGS)"
    override val hargaStandar = "Standard Price"
    override val hargaStandarBerlakuTemplate = "Standard price (%s) applies to all stalls."
    override val hargaKhususDiLapakLabel = "Custom Stall Prices:"
    override val daftarLapakDanHarga = "Stalls & Pricing"
    override val lapakTerdaftarTemplate = "%d stalls registered"
    override val informasiHargaLapak = "Stall Pricing Information"
    override val informasiHargaLapakDesc = "Set custom selling prices for each stall below. When you select a stall during Deposit, prices are automatically applied."
    override val belumAdaLapakTerdaftarJudul = "No Stalls Registered"
    override val belumAdaLapakTerdaftarDesc = "Tap the 'Add Stall' button below to create your first selling stall."
    override val statusLapakLabel = "Stall Status:"
    override val hargaProdukDiLapakTemplate = "Product Prices at %s:"
    override val hargaOtomatisSaatSetoran = "Prices below are automatically used when recording deposits for this stall"
    override val belumAdaMenuAktifUntukLapak = "No active menu items yet. Add menu items in the Menu List tab first."
    override val belumDiisi = "Not set"
    override val isiHppDanHarga = "Set COGS & Price"
    override val tambahProdukKeLapak = "Add Product to Stall"
    override val produkDisetorLapakLabel = "Products Deposited at This Stall:"
    override val belumAdaProdukDiLapak = "No products assigned to this stall yet. Tap + Add Product below."
    override val pilihProdukDisetor = "Select Products Deposited at This Stall:"
    override val produkUnitTemplate = "%d products"
    override val hapusDariLapak = "Remove product from stall"
    override val hargaDiLapakKosongHint = "%s (not set)"
    override val labaPrefix = "Profit:"
    override val modalHppPrefix = "Cost (COGS):"
    override val fotoLapakOpsional = "Stall Photo (Optional)"
    override val fotoMenuMakanan = "Food Menu Photo"
    override val pilihFoto = "Choose Photo"
    override val gantiFoto = "Change"
    override val contohLapakHint = "E.g., Stall A, Market Corner"
    override val lokasiJalanLapakHint = "Stall location / address..."
    override val catatanLapakOpsional = "Stall Notes (Optional)"
    override val catatanLapakHint = "Keeper name, opening hours, etc..."
    override val aturHargaJualLapakIni = "Set Selling Prices for This Stall:"
    override val standarPrefix = "Standard:"
    override val editMenuMakanan = "Edit Food Menu"
    override val contohMenuHint = "E.g., Beef Burger, Spring Roll"
    override val contohSatuanHint = "pcs / portion / pack / cup"
    override val hppModalPerPorsi = "COGS (Cost per Unit)"
    override val contohHppHint = "E.g., 5,000"
    override val hargaJualStandar = "Standard Selling Price"
    override val contohHargaStandarHint = "E.g., 10,000"
    override val hargaJualMasingLapak = "Selling Price per Stall:"
    override val aturHargaBerbedaDesc = "Set different selling prices for each stall"
    override val aturSingkat = "Manage"
    override val statusPrefix = "Status:"
    override val editSingkat = "Edit"
    override val infoAturHargaNotice = "Select a food menu, then customize its selling price for each stall."
    override val hargaUntukMenuTemplate = "Price for %s (Standard Price: %s / %s)"
    override val tambahMenu = "Add New Menu"
    override val tambahMenuPendek = "Add Menu"
    override val editMenu = "Edit Menu"
    override val hapusMenu = "Delete Menu"
    override val konfirmasiHapusMenu = "Delete this food from menu?"
    override val namaMenu = "Food Name"
    override val namaMenuHint = "E.g., Burger, Sandwich, etc."
    override val hargaJual = "Base Price"
    override val satuan = "Unit"
    override val statusMenu = "Menu Status"
    override val aktif = "Active"
    override val nonaktif = "Inactive"
    override val snapshotPriceNotice = "Past transaction prices remain preserved safely (snapshot)."
    override val menuKosong = "No menu items yet. Add your first food item!"
    override val hargaKhususLapak = "Set Stall Prices"
    override val aturHargaPerLapak = "Stall Specific Price Setup"

    override val manajemenLapak = "Stall Management"
    override val tambahLapak = "Add New Stall"
    override val tambahLapakPendek = "Add Stall"
    override val editLapak = "Edit Stall"
    override val hapusLapak = "Delete Stall"
    override val konfirmasiHapusLapak = "Delete this stall from list?"
    override val namaLapakLabel = "Stall Name"
    override val alamatLapak = "Address / Location Notes (Optional)"
    override val pilihLapak = "Select Destination Stall"
    override val lapakKosong = "No stalls registered yet. Add a new stall!"

    override val judulPengaturan = "Settings"
    override val temaDanBahasa = "Theme & Language"
    override val temaDanBahasaDesc = "Customize app appearance and language"
    override val pilihanBahasa = "App Language"
    override val temaTampilan = "Appearance Theme"
    override val temaTerang = "Light Mode"
    override val temaGelap = "Dark Mode"
    override val temaTerangSingkat = "Light"
    override val temaGelapSingkat = "Dark"
    override val backupDanPemulihan = "Backup & Restore"
    override val backupDanPemulihanDesc = "Save data to Google Drive or restore a backup"
    override val terakhirBackupPrefix = "Last backup:"
    override val belumPernahDicadangkan = "Never backed up yet"
    override val backupKeGoogleDrive = "Backup to Google Drive"
    override val bagikanBackup = "Share"
    override val pemulihanData = "Restore Data"
    override val kirimSimpanBackupChooser = "Send / Save Backup to Google Drive"
    override val konfirmasiPulihkanJudul = "Confirm Data Restore"
    override val konfirmasiPulihkanDesc = "Are you sure you want to restore data from this backup file? Current transactions, stalls, and menu items will be updated from the backup."
    override val pulihkanSekarang = "Restore Now"
    override val backupBerhasilDisimpanJudul = "Backup Saved Successfully"
    override val backupBerhasilDisimpanDesc = "Your Catat Jualan backup file has been created and saved. You can store it in Google Drive or restore it anytime."
    override val selesai = "Done"
    override val tutorialSingkat = "Quick Tutorial"
    override val tutorialSingkatDesc = "Short guide on how to use this app"
    override val tutorialHeaderTitle = "Quick Start Guide"
    override val tutorialHeaderSubtitle = "Follow these 5 simple steps to track your daily culinary sales and stall deposits effortlessly."
    override val tutorialStep1Title = "1. Add Menu Items & Stalls"
    override val tutorialStep1Desc = "Open the Menu tab at the bottom. Add your food items with unit cost (COGS) and standard price. Then switch to the Stall List tab to add stalls and set custom prices per stall."
    override val tutorialStep2Title = "2. Record Daily Deposits"
    override val tutorialStep2Desc = "Go to the Deposits tab, choose the date and destination stall, and set delivered quantities with the (-) and (+) buttons. If a stall is closed, switch to Stall Closed mode."
    override val tutorialStep3Title = "3. Enter Sales & Leftovers"
    override val tutorialStep3Desc = "After sales wrap up, open the Sales tab. Tap a stall card and enter quantities sold. Remaining items and total bills are calculated automatically."
    override val tutorialStep4Title = "4. Record Payments & View Reports"
    override val tutorialStep4Desc = "Open the History tab to view all transactions or Business Reports per stall. Tap any transaction to record payments (Cash, Transfer, or QRIS) until fully paid."
    override val tutorialStep5Title = "5. Backup & Restore Data"
    override val tutorialStep5Desc = "Visit Settings → Backup & Restore regularly to save a backup file to Google Drive so your records stay safe when switching phones."
    override val tutorialTipsTitle = "Handy Tip"
    override val tutorialTipsDesc = "You can personalize your business name, culinary icon, and badge color from the top card on the Settings screen."
    override val resetData = "Load Multi-Stall Demo"
    override val resetDataDesc = "Populate database with Stall A, B, C with custom prices to test workflows."
    override val konfirmasiReset = "Load multi-stall demo data?"
    override val dataKembaliKeAwal = "Multi-stall demo data loaded successfully!"
    override val tentangCatatJualan = "About Catat Jualan"
    override val deskripsiAplikasi = "Catat Jualan is a simple culinary management app to help owners track food deliveries to multiple stalls, custom stall prices, sales results, leftover food, revenue, and daily payments organized and practically."
    override val versiAplikasi = "Version 1.1.0 (Multi-Stall)"
    override val namaPengembang = "Developer: Rafline Dev"
    override val developerRafline = "Rafline Dev"
    override val madeWithCare = "Made with care by Rafline Dev."
    override val kembali = "Back"
    override val versiTrialLabel = "Trial Version (30 Minutes)"
    override val fullVersionLabel = "Full Version"
    override val statusTrialBadge = "Status: Trial Version (30-Min Access)"
    override val statusFullBadge = "Status: Full Version (Full Access)"
    override val kontakPrefix = "Contact:"
    override val batasTrialAboutDesc = "Trial Limits: 30-minute access, max 2 stalls, and 2 products.\nTo upgrade to Full Version, please contact the email above."
    override val versiPenuhAboutDesc = "Full Version: Permanent access with unlimited time, stalls, and products."
    override val splashTagline = "Culinary Sales & Deposit Management"

    override val trialLimitTitleTemplate = "Trial Version Limit (%s)"
    override val trialLimitDescTemplate = "Trial Version is limited to %s. To unlock unlimited items and permanent access, please upgrade to Full Version by contacting the developer:"
    override val hubungiViaEmail = "Contact via Email"
    override val kirimEmailVia = "Send Email..."
    override val trialExpiredTitle = "Trial Period Ended (30 Minutes)"
    override val trialExpiredSubtitle = "Your Trial Access Time Has Expired"
    override val trialExpiredDescTemplate = "Your 30-minute trial of Catat Jualan has ended. To continue using the app with unlimited permanent access, please upgrade to Full Version by contacting: %s"
    override val dapatkanFullVersion = "Get Full Version:"
    override val salinAlamatEmail = "Copy Email Address"
    override val emailDisalinPrefix = "Email copied:"
    override val silakanHubungiPrefix = "Please contact:"
    override val msgLapakDitambahkan = "Stall %s added successfully"
    override val msgLapakDiperbarui = "Stall %s updated successfully"
    override val msgLapakDihapus = "Stall deleted"
    override val msgHargaDisimpan = "Price saved successfully"
    override val msgMenuDitambahkan = "Menu %s added successfully"
    override val msgMenuDiperbarui = "Menu %s updated successfully"
    override val msgMenuDihapus = "Menu deleted"
    override val msgBackupDisimpan = "Backup saved successfully"
    override val msgRestoreBerhasil = "Data restored successfully from backup"
    override val msgRestoreGagal = "Restore failed: Invalid backup file format"
    override val msgTrialMaxLapakTemplate = "Trial Limit: Maximum 2 Stalls. Contact %s for Full Version."
    override val msgTrialMaxProdukTemplate = "Trial Limit: Maximum 2 Products. Contact %s for Full Version."

    override val profilUsaha = "Business Profile"
    override val ketukUntukEditProfil = "Tap to edit business profile"
    override val editProfilUsaha = "Edit Business Profile"
    override val pratinjauLangsung = "Live preview for profile card & home header"
    override val namaUsahaLabel = "Business Name"
    override val namaUsahaHint = "E.g., Kitchen Corner, Catat Jualan..."
    override val taglineUsahaLabel = "Tagline / Short Description (Optional)"
    override val taglineUsahaHint = "E.g., Homemade Snacks & Catering"
    override val taglinePreviewPlaceholder = "Culinary & Daily Stall Management"
    override val pilihIkonUsaha = "Choose Culinary Icon"
    override val pilihWarnaIkon = "Icon Background Color"
    override val simpanProfil = "Save Profile"
    override val profilBerhasilDisimpan = "Business profile saved!"
    override val ketukUntukGantiTema = "Tap to switch appearance"
    override val bahasaIndonesiaDesc = "Indonesian app interface"
    override val bahasaEnglishDesc = "English app interface"

    override val authSubtitle = "Sign in with Google to manage and sync your culinary business"
    override val authTabMasuk = "Sign In"
    override val authTabDaftar = "Activate New"
    override val authMasukDenganGoogle = "Sign in with Google"
    override val authDaftarDanAktifkan = "Register & Activate with Google"
    override val authAktifkanAkunSekarang = "Activate License Code"
    override val authNamaUsahaLabel = "Business / Owner Name"
    override val authNamaUsahaHint = "E.g., Kitchen Corner"
    override val authKodeAktivasiLabel = "Purchase Activation Code"
    override val authKodeAktivasiHint = "APP-XXXX-XXXX"
    override val authBeliKodeAktivasi = "Buy Activation Code / Contact Admin"
    override val authInfoGoogleSignIn = "Sign in with Google to automatically back up and sync your menus, stalls, and sales transactions in the cloud."
    override val authInfoAktivasiDibutuhkan = "Your Google account does not have an active license yet. Enter your Business Name and one-time Activation Code below."
    override val authAkunTerhubungPrefix = "Google Account:"
    override val authGantiAkunGoogle = "Switch Google Account"
    override val authErrorInvalidCode = "Activation code is invalid or has already been used."
    override val authErrorDeviceMismatch = "This account is already bound to another device. One account can only be used on 1 phone."
    override val authErrorAccountDisabled = "This account is currently disabled. Please contact Admin."
    override val authErrorBusinessNameRequired = "Please enter your Business / Owner Name."
    override val authErrorCodeRequired = "Please enter your Purchase Activation Code."
    override val authMemverifikasiSesi = "Loading account & syncing data..."
    override val authAktivasiBerhasil = "Activation successful! Welcome to Catat Jualan."
    override val authWhatsappPrefill = "Hello Admin, I would like to purchase an Activation Code for the Catat Jualan app."

    override val akunDanLisensi = "Google Account & Cloud"
    override val akunTerhubungLabel = "Active Account"
    override val kodeLisensiLabel = "License Code"
    override val perangkatTerikatLabel = "Device ID"
    override val keluarAkun = "Sign Out"
    override val konfirmasiKeluarJudul = "Sign Out of Account?"
    override val konfirmasiKeluarDesc = "Your business data stays safely synced in the cloud and will automatically return whenever you sign back in with this Google account."
    override val keluarSekarang = "Sign Out"

    override val pengeluaranOperasionalDanModal = "Expenses & Capital"
    override val pengeluaranOperasionalDanModalDesc = "Track daily operational costs & raw material capital"
    override val tambahPengeluaran = "Add Expense"
    override val kategoriPengeluaran = "Expense Category"
    override val kategoriOperasional = "Operational Cost"
    override val kategoriModal = "Material Capital"
    override val judulPengeluaran = "Expense Title / Item"
    override val judulPengeluaranHint = "E.g., Gas cylinder, cooking oil, packaging"
    override val nominalPengeluaran = "Amount"
    override val tanggalPengeluaran = "Expense Date"
    override val totalPengeluaranLabel = "Total Expenses"
    override val totalBiayaOperasionalLabel = "Operational"
    override val totalModalBahanLabel = "Material Capital"
    override val belumAdaPengeluaran = "No expense records for this period yet"
    override val msgPengeluaranDitambahkan = "Expense \"%s\" recorded"
    override val msgPengeluaranDihapus = "Expense record deleted"
    override val konfirmasiHapusPengeluaran = "Delete this expense record?"
    override val hppTerjualLabel = "COGS Sold"
    override val labaKotorLabel = "Gross Profit"
    override val labaBersihLabel = "Net Profit"
    override val rumusLabaBersihHint = "Revenue − COGS Sold − Operational & Material Expenses"

    override val unduhDanBagikan = "Download & Share"
    override val pilihFormatLaporan = "Download & Share Report"
    override val pilihFormatLaporanDesc = "Choose PDF, Excel (.xlsx), or Image (.png) to save to your phone or share via WhatsApp"
    override val formatPdfJudul = "PDF Document (.pdf)"
    override val formatPdfDesc = "Clean printable report with revenue & net profit"
    override val formatExcelJudul = "Excel Spreadsheet (.xlsx)"
    override val formatExcelDesc = "Multi-sheet workbook: Summary, Transactions, Expenses"
    override val formatGambarJudul = "Summary Image (.png)"
    override val formatGambarDesc = "Visual summary card ready to share on WhatsApp"
    override val simpanKePerangkat = "Save"
    override val bagikanSekarang = "Share"
    override val laporanTersimpanPrefix = "Report saved:"
    override val gagalMembuatLaporan = "Failed to generate report file"
}

object TranslationHelper {
    val ID: AppStrings = IndonesianStrings
    val EN: AppStrings = EnglishStrings

    fun get(lang: AppLanguage): AppStrings = when (lang) {
        AppLanguage.INDONESIAN -> ID
        AppLanguage.ENGLISH -> EN
    }
}
