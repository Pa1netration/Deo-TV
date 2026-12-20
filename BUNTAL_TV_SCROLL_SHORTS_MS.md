# Buntal TV 33.01 — Cinematic Navigation & Shorts Update

Patch overlay untuk repository yang telah menggunakan Home Cinematic Fix. Ekstrak di akar SmartTube-master. Tidak menggantikan keseluruhan kod sumber.

## Perubahan
- Header kekal di atas. Empat tab kandungan (Home, Shorts, Kids, History) berada dalam kumpulan berasingan daripada Settings, Search, Voice dan Profile. Jarak tab 8–16dp keseluruhan antara tab; divider dan ruang tambahan sebelum utiliti. Label tab mengikut lebar kandungan, bar tab boleh scroll mendatar pada skrin sempit. Settings ialah ikon gear tanpa teks pada lebar kurang 850dp; nama aksesibiliti dikekalkan.
- Featured menggunakan RowPresenter tersendiri sebagai baris pertama dalam adapter Home, bukan panel tetap di luar senarai. Carousel manual dan butang asal kekal. Baris biasa tidak dipindah keluar daripada Leanback. Baris Featured tidak ditambah pada tab lain.
- Semasa memainkan Shorts dengan overlay pemain tersembunyi, DPAD_DOWN memilih Short seterusnya dalam kumpulan asal, DPAD_UP memilih Short sebelumnya. Kandidat video biasa, upcoming, atau yang ditolak penapis dilangkau. Jika tiada video seterusnya dalam kumpulan yang sudah dimuatkan, cuba continuation asal apabila token tersedia; permintaan pendua dihadkan dan callback lapuk diabaikan. Jika tiada calon atau continuation gagal, kekal pada video semasa (tiada fallback video biasa). Dalam overlay pemain, D-pad kekal untuk memilih kawalan. Child Mode asal tidak dilangkau. Modifikasi ini tidak menambah auto-scroll, auto-loop atau pemain baharu.
- Video sasaran masuk melalui onNewVideo/openVideoInt asal serta pemeriksaan metadata/format yang sedia ada. Tiada perubahan pada ContentSafetyPolicy, VideoGroup, Home fallback atau pemuat thumbnail.

## Ujian
- Parser Java (JavacTask, Java 8): 5 fail lulus sintaks sahaja; bukan kompilasi Android/type-check.
- 23/23 ujian unit ContentSafetyPolicy sedia ada lulus.
- Belum diuji: binaan Gradle, fokus pada TV, scroll Featured, pemuatan continuation, main balik dan penggunaan memori. Android SDK/submodul lengkap tidak tersedia secara lokal.

## Pemasangan
1. Simpan ZIP ke Download, buka Termux dan cd ~/BuntalBuild/SmartTube-master.
2. unzip -o ~/storage/downloads/Buntal_TV_33.01_Cinematic_Scroll_Shorts.zip
3. git add . && git commit -m "Refine cinematic header, scrollable featured and Shorts remote" && git push origin main
4. gh workflow run build-buntal.yml --ref main
5. Semak Actions, muat turun artifact jika APK berjaya. Simpan APK versi stabil terdahulu untuk rollback. Jika signature tidak sama, jangan menyahpasang tanpa backup data penting.
