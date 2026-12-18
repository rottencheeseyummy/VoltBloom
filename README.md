# VoltBloom

Animasi pengisian daya untuk Android 8.0 ke atas, dibuat dengan Kotlin dan Canvas. Gambar bergerak dibuat langsung di perangkat. Aplikasi tidak memerlukan akses internet.

## Cara memakai

1. Pilih Pulsar, Saturnus, Medusa, Apollo, Lotus, Ombak, Plasma, atau Komet. Geser deretan kartu untuk melihat semua pilihan.
2. Pilih satu dari enam palet, kecepatan 0,5× sampai 2×, dan durasi 5, 10, 20, atau 30 detik. Ketuk **Pratinjau layar penuh** untuk mencoba tanpa charger.
3. Ketuk **Aktifkan saat dicas**, izinkan VoltBloom tampil di atas aplikasi lain, lalu kembali ke aplikasi. Izinkan notifikasi agar tombol **Matikan** mudah dijangkau.
4. Sambungkan charger saat layar menyala. Jika sudah tersambung, cabut lalu pasang kembali. Ketuk animasi atau cabut charger untuk menutupnya lebih awal.

VoltBloom menampilkan lapisan sementara di atas aplikasi. Animasi sistem bisa tetap muncul. Android dapat menyembunyikan lapisan di layar kunci dan aplikasi tertentu. VoltBloom tidak membuka kunci atau memaksa layar menyala. Aktifkan lagi setelah restart atau jika sistem menghentikan layanan.

## Build

Gunakan JDK 17, Android SDK 35 dan Gradle Wrapper. Jalankan `./gradlew assembleDebug` atau `gradlew.bat assembleDebug` pada Windows. APK tersedia di `app/build/outputs/apk/debug/app-debug.apk`.

## Uji perangkat

- Ubah gaya dan palet, buka kembali aplikasi dan periksa apakah pilihan tersimpan.
- Aktifkan layanan saat pengisi daya sudah terpasang. Periksa bahwa animasi hanya muncul setelah sambungan baru.
- Uji cabut, ketuk dan waktu habis secara terpisah. Pastikan layar kembali bisa digunakan.
- Matikan layanan lalu pasang ulang charger untuk memastikan animasi berhenti.

## Ikon dan APK

Unduh APK terbaru di [GitHub Releases](https://github.com/rottencheeseyummy/VoltBloom/releases/latest).

[Wikipe-tan Avatar](https://commons.wikimedia.org/wiki/File:Wikipe-tan_Avatar.png) oleh SunRuikang dan Kasuga~enwiki dari Wikimedia Commons. PNG asli dipasang di atas gradasi biru, mint, dan ungu. Ilustrasi dan komposisi ikon adaptif menggunakan [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/).
