# Buntal TV 33.01 — Performance Optimization / UI Preview 9

Prasyarat: UI Preview 8 (Safety Engine 2.0) selepas semua patch Preview 2–7. Baseline 8 diluluskan oleh pengguna. Patch ini memfokuskan cold start pada MECOOL KM2 tanpa mengubah enjin pemain atau penapis.

## Perubahan
- SplashPresenter: pindahkan panggilan warmUpCacheIfNeeded daripada post segera kepada postDelayed 5 saat. Kerja ini masih menggunakan laluan asal (bukan dipindah ke thread lain); jika Home sangat lambat, kedua-duanya masih boleh bertindih. Tugas penyediaan lain 10s dan semakan kemas kini 20s kekal.
- Jangan bina AccountSelectionPresenter semasa boot jika pilihan pemilihan akaun semasa boot dimatikan. Pemeriksaan kata laluan akaun asal kekal. Jangan bina StreamReminderService jika tiada peringatan tertunda; toggleReminder masih memulakan servis seperti asal.
- BrowseFragment: gabungkan pembinaan semula tab yang dijadualkan dalam giliran main-thread yang sama; batalkan callback semasa onDestroyView. Bina Featured hanya apabila video yang layak diterima, kekalkan scrollable row, carousel, tindakan dan pemeriksaan keselamatan. Jangan panggil Glide.clear jika belum ada permintaan Featured. Lepaskan rujukan komponen Featured apabila view dimusnahkan.
- GlideCachingModule: cache disk thumbnail 10 MiB -> 24 MiB. Tambahan maksimum konfigurasi 14 MiB, bukan peruntukan RAM 14 MiB. Tidak memadam data aplikasi. Kesan bergantung pada cache yang tersedia dan prestasi storan.
- MainApplication, SplashActivity, BrowseActivity dan BrowseFragment: log BuntalStartup dengan uptime relatif kepada permulaan Application.onCreate; first pre-draw ialah sebelum bingkai dipaparkan, dan Home content delivered ialah data diterima adapter, bukan bukti thumbnail telah siap. Masa sebelum Application.onCreate tidak termasuk. Abaikan masa sejak proses lama untuk warm start.

## Pemasangan patch
Di repository sedia ada melalui Termux:
```
cd ~/BuntalBuild/SmartTube-master
unzip -o ~/storage/downloads/Buntal_TV_33.01_Performance_Startup_Update.zip
git add common smarttubetv BUNTAL_PERFORMANCE_STARTUP_MS.md
git commit -m "Optimize Buntal TV startup and thumbnail cache"
git push origin main
gh workflow run build-buntal.yml --ref main
```
Simpan APK Preview 8 sebagai sandaran. Pasang hasil GitHub dengan sijil yang sepadan jika mahu kemas kini di tempat. Jangan padam data/cache sebelum perbandingan biasa. Jika tandatangan berlainan, jangan terus nyahpasang tanpa menyimpan data/tetapan yang diperlukan.

## Ujian di KM2
1. Preview 8: paksa henti aplikasi (bukan clear data), kembali ke launcher, ukur dari tekan OK sehingga header muncul, kemudian sehingga kad pertama muncul. Ulang 3–5 kali dengan rangkaian yang sama; ambil median. Ulang selepas memasang Preview 9. Catat cold start secara berasingan daripada buka semula aplikasi tanpa force-stop.
2. Uji Home, scroll Featured, Kids, History, Settings, Search, log masuk sedia ada, Shorts autoplay, Up/Down dan main balik biasa. Uji peringatan yang sudah diset jika menggunakan ciri itu.
3. Jika ADB sudah tersedia dan dibenarkan pada peranti, `adb logcat -d -s BuntalStartup:I` menunjukkan peringkat. Jika menggunakan ADB, log `ActivityTaskManager` juga boleh membantu mengukur masa launcher-ke-paparan. Tiada keperluan root.
4. Jika freeze berterusan, berikan tempoh, peringkat yang lambat dan log BuntalStartup jika ada. Jangan kongsi token, data akaun atau log sensitif.

## Pengesahan setempat
- 57/57 ujian Safety Engine dan 12/12 ujian Shorts lulus menggunakan javac/Java.
- 6/6 fail Java diubah lulus parsing sintaks JDK (bukan semakan type Android).
- Kompilasi Android, ukuran cold-start, penggunaan RAM, FPS dan prestasi cache belum diuji. Submodul dan Android SDK tidak tersedia setempat. Tiada pengubahsuaian TLS/Conscrypt, sekatan kandungan, ExoPlayer, bitrate, prebuffer, workflow atau tandatangan. Tiada jaminan masa pelancaran baharu sebelum ujian peranti.
