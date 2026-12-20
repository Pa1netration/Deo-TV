# Buntal TV 33.01 — Cinematic Shorts, UI Preview 5

Asas: Build Kit + Navigation Fix + Home Cinematic Fix + Cinematic Scroll Shorts + Cinematic Player Update (UI Preview 4). Patch ini menggantikan PlaybackFragment.java versi Preview 4 dan menambah dua kelas Java dan tiga sumber XML. Jangan pasang di atas sumber SmartTube asal tanpa patch terdahulu.

## Perubahan
- HUD baca sahaja di ruang sisi video Shorts potret: tajuk, saluran, garis masa, durasi, panduan remote. Tidak mengubah SurfaceView, ExoPlayer, nisbah aspek, audio atau sari kata. Panel hilang jika ruang sisi tidak mencukupi, orientasi bukan potret, video belum siap, kawalan penuh muncul, window hilang fokus atau PIP. HUD tidak menerima fokus/klik; Up/Down, OK dan Back kekal menggunakan pengendali sedia ada. Panduan Up/Down disembunyikan jika Child Mode aktif atau tiada kumpulan video. Tiada autoplay, loop atau prefetch baharu ditambah; tetapan asal main balik kekal.
- HUD dikemas kini setiap 500 ms semasa Shorts aktif dan kawalan tersembunyi. Callback dibuang apabila view dimusnahkan, pemain dilepaskan, aktiviti pause/stop, atau kawalan penuh dibuka. Tiada pengambilan data rangkaian tambahan.
- Penapis dan fungsi keselamatan sebelum main balik tidak diubah. HUD tidak memaparkan metadata video yang ditolak penapis sedia ada.
- Bahasa UI baharu: Inggeris dan Melayu (bergantung locale aplikasi).

## Pasang patch dalam repositori yang telah menerima Preview 4
```
cd ~/BuntalBuild/SmartTube-master
unzip -o ~/storage/downloads/Buntal_TV_33.01_Cinematic_Shorts_Update.zip
git add smarttubetv safety-tests/BuntalShortsMetricsTest.java safety-tests/run-shorts.sh BUNTAL_SHORTS_REDESIGN_MS.md
git commit -m "Redesign Buntal TV Shorts player"
git push origin main
gh workflow run build-buntal.yml --ref main
```

## Ujian
- 23/23 ujian peraturan penapis lama lulus.
- 12/12 ujian geometri dan kemajuan timeline baharu lulus (Java tulen).
- 3 fail Java lulus parse sintaks, 3 XML lulus parse struktur. Ini bukan type checking Android/AAPT atau ujian peranti. Kompilasi dan ujian TV belum dijalankan kerana SDK tidak tersedia.

Uji video Shorts potret, Up/Down, OK untuk membuka kawalan, Back untuk kembali, video biasa, pause/resume dan PIP. Uji juga TV 720p/1080p dan apabila video Shorts landskap atau zoom memenuhi skrin: HUD sengaja disembunyikan. Jika tiada video bersebelahan, pengendali lama boleh tidak melakukan apa-apa atau meminta halaman Shorts tambahan. Simpan APK stabil dan commit sebelumnya untuk rollback.
