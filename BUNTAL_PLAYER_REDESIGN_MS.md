# Buntal TV 33.01 — Cinematic Player Update (UI Preview 4)

## Asas
Build Kit 33.01 + Navigation Fix + Home Cinematic Fix + Cinematic Scroll & Shorts Update, digunakan mengikut urutan tersebut. Pengguna melaporkan versi terakhir berjalan lancar pada TV. Patch ini tidak mengandungi APK.

## Perubahan
- Overlay pemain: gradient gelap, tajuk 24sp, metadata 15sp, label Buntal TV, chip maklumat kualiti sebenar dan jam mengikut tetapan asal.
- Baris kawalan utama dan tambahan tidak lagi berkongsi lebar dengan label kualiti/masa. Susunan fokus utama -> seek -> tambahan dikekalkan. Masa semasa/durasi dan masa tamat/masa baki dipisah daripada baris butang.
- Latar butang bulat; Play/Pause merah; fokus D-pad mempunyai sempadan putih 2dp. Ikon, aksi asal, long-click, label aksesibiliti dan tooltip asal kekal. Tiada aksi baharu atau perubahan susunan adapter.
- SeekBar 4dp / 6dp ketika fokus; penanda putih, progres merah, buffer kelabu. Logik seek, segmen, preview storyboard dan tindakan remote asal dikekalkan. Pengiraan piksel diberi guard apabila max belum tersedia.
- Kad cadangan pemain menggunakan VideoCardPresenter(true) yang telah wujud dalam versi Home Cinematic, dengan sudut membulat. Feed dan listener asal kekal.
- Tiada perubahan terhadap ExoPlayer, surface video, subtitle renderer, logik penapisan, Home/Featured, navigation bar, atau pertukaran Shorts. Menu dialog resolusi, kelajuan, subtitle dan tetapan menggunakan pelaksanaan asal.

## Pemasangan pada repository sedia ada
Simpan ZIP di Download. Dalam Termux:
```
cd ~/BuntalBuild/SmartTube-master
git status --short
```
Pastikan perubahan sebelum ini sudah di-commit dan tiada kerja belum disimpan. Kemudian:
```
unzip -o ~/storage/downloads/Buntal_TV_33.01_Cinematic_Player_Update.zip
git add smarttubetv BUNTAL_PLAYER_REDESIGN_MS.md
git commit -m "Redesign Buntal TV cinematic player"
git push origin main
gh workflow run build-buntal.yml --ref main
```
Muat turun APK daripada Artifacts jika kompilasi berjaya. Simpan APK stabil dan kod sumber sebelumnya. Jika perlu kembali ke versi lama, revert commit khusus patch ini menggunakan git revert <commit-hash>, push dan bina semula. Jangan padam data aplikasi hanya untuk menguji UI.

## Pengesahan sebelum pembungkusan
- 23/23 ujian unit polisi kandungan sedia ada lulus.
- 5 fail Java lulus parse sintaks Javac (bukan type-check Android).
- 7 fail XML well-formed; rujukan kepada aset XML baharu tersedia.
- Semua 20 ID pemain asal dikekalkan, termasuk kelas paparan yang digunakan oleh kod; urutan fokus top-edge -> primary -> seek -> secondary kekal secara struktur.
- Tiada pertindihan fail dengan tiga patch incremental sebelumnya.
- Perubahan PlaybackFragment terhad kepada pemilihan gaya kad cadangan.
- Android SDK, submodul dan Gradle lengkap tidak tersedia di sini: tiada kompilasi Android, rendering sebenar, atau ujian pada peranti. Ujian unit tidak membuktikan semua kandungan tidak sesuai disekat.

## Senarai semak TV
1. Buka video biasa, tekan OK, semak tajuk, butang, masa dan kualiti; pastikan overlay hilang apabila ditutup.
2. Uji D-pad kiri/kanan untuk seek, OK untuk confirm/play-pause, Back untuk keluar, dan thumbnail storyboard jika tersedia.
3. Uji semua aksi asal (quality, subtitle, speed, previous/next, menu panjang), termasuk jam dan masa tamat jika diaktifkan.
4. Uji video live dan video menegak; semak cadangan video dan semua butang dapat difokuskan pada resolusi TV anda.
5. Uji Home, Featured scroll, Shorts Up/Down, Kids, History dan Settings sebagai regresi.
6. Jika UI terlalu padat pada peranti kecil, semak tetapan bilangan butang asal. Saiz butang dan bilangan aksi tidak ditukar; prestasi sebenar belum diukur.

## Fail sumber yang disertakan
- `smarttubetv/src/main/res/layout/lb_playback_transport_controls_row.xml`
- `smarttubetv/src/main/res/values/buntal_player_styles.xml`
- `smarttubetv/src/main/res/drawable/buntal_player_meta_chip.xml`
- `smarttubetv/src/main/res/drawable/buntal_player_button.xml`
- `smarttubetv/src/main/res/drawable/buntal_player_play_button.xml`
- `smarttubetv/src/main/res/drawable/player_background_controls.xml`
- `smarttubetv/src/main/res/drawable/player_background_suggestions.xml`
- `smarttubetv/src/main/java/com/liskovsoft/smartyoutubetv2/tv/ui/mod/leanback/playerglue/tooltips/ControlButtonPresenterSelector.java`
- `smarttubetv/src/main/java/com/liskovsoft/smartyoutubetv2/tv/ui/mod/leanback/playerglue/tweaks/MaxControlsVideoPlayerGlue.java`
- `smarttubetv/src/main/java/com/liskovsoft/smartyoutubetv2/tv/ui/mod/leanback/playerglue/tweaks/PlaybackTransportRowPresenter.java`
- `smarttubetv/src/main/java/com/liskovsoft/smartyoutubetv2/tv/ui/mod/leanback/misc/SeekBar.java`
- `smarttubetv/src/main/java/com/liskovsoft/smartyoutubetv2/tv/ui/playback/PlaybackFragment.java`
