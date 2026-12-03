# StitchTally — Kebijakan Privasi

**Terakhir Diperbarui:** 2026-12-03 · **ID Paket:** `io.appfactory.stitchtally`

> **Bahasa:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | **Bahasa Indonesia** | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Data Rajut di Perangkat Lebih Utama
Proyek rajut dan crochet, penghitung pengulangan terkait, target baris, perhitungan gauge, dan inventaris stok benang Anda berjalan **100% di perangkat Anda** menggunakan penyimpanan lokal Room dan DataStore.

## 2. Tanpa Iklan & Tanpa Pelacak
StitchTally tidak mengandung **SDK periklanan**, **analitik perilaku**, atau **pustaka pelacakan pihak ketiga**.

## 3. Mode Offline Sumber Terbuka (Varian `foss`)
Build sumber terbuka `foss` (didistribusikan di F-Droid, IzzyOnDroid, dan GitHub Releases) memiliki **nol SDK cloud dan nol telemetri jaringan**. Semua proyek, penghitung, dan ekspor JSON/PDF tetap tersimpan ketat di perangkat kecuali Anda membagikannya secara eksplisit melalui Android Share.

## 4. Sinkronisasi Cloud & Pembantu AI Opsional (Varian `play`)
Masuk ke akun sepenuhnya opsional. Jika Anda memilih masuk dengan Google atau Email di build Google Play:
- Autentikasi diisolasi pada tenant Identity Platform khusus StitchTally (`stitch-tally-bsqw3`).
- Snapshot cadangan cloud disimpan secara eksklusif di bawah UID Anda dalam database Firestore StitchTally yang terisolasi (`stitch-tally`).
- Pembantu Pola & Benang AI hanya mengirim pertanyaan opsional Anda saat Anda mengetuk tombol saran secara eksplisit.
- Anda dapat keluar atau menghapus akun dan cadangan cloud Anda secara permanen kapan saja dari **Setelan**.

## 5. Kontrol Penyimpanan Lokal & Portabilitas Data
Anda memegang kendali penuh atas data Anda setiap saat:
- Ekspor semua proyek, penghitung, target, dan stok benang sebagai JSON portabel langsung dari **Setelan**.
- Ekspor Kartu Proyek PDF siap cetak melalui Android Share Sheet.
- Bersihkan cache ekspor sementara dengan satu ketukan.
- Hapus proyek individual atau akun cloud Anda secara permanen kapan saja di dalam aplikasi.
