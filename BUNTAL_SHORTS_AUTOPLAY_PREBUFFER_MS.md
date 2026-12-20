# Buntal TV 33.01 — Shorts Autoplay & Prebuffer (Preview 6)

Asas: Cinematic Shorts Update / UI Preview 5, dengan semua patch terdahulu. Terapkan ZIP pada root SmartTube-master, bukan pada APK. Lima fail Java, satu fail panduan.

## Perubahan
- Klik/OK pada tab Shorts mempersenjatai satu permintaan autoplay. Pilih video pertama yang mempunyai video, bukan live/upcoming, daripada kumpulan Shorts yang lulus penapis. Jika tiada calon pada respons awal, paparkan grid asal. Kembali dengan Back, tukar tab atau pilih video secara manual membatalkan permintaan; fokus sahaja tidak mencetuskan autoplay. Child Mode asal tidak dipintas.
- Setelah Short sedang dimainkan di foreground, tunggu sehingga pemain tidak loading, semak calon Short seterusnya daripada kumpulan sedia ada. Lima percubaan semakan dengan sela 1.5s. Tiada permintaan continuation baharu ditambah; continuation asal berfungsi seperti sebelum ini.
- Semak metadata dan format dengan laluan keselamatan asal. Simpan satu hasil yang sudah disahkan selama maksimum 45 saat, hanya untuk objek video dan ID sama. Semak lagi peraturan format dan status sekatan sewaktu main balik. Jika tidak tersedia, gunakan laluan biasa.
- Untuk DASH statik tanpa DRM, pilih satu representasi audio dan satu video (ID format semasa diutamakan; jika tiada, saiz/bitrate terhampir). Baca prefix maksimum 512 KiB audio dan 2 MiB video, cache LRU 16 MiB dalam cache aplikasi. Cache bersifat best effort; main balik hanya membaca cache bagi objek format yang dipraambil dan URL sepadan, tidak menunggu writer. Tiada decoder kedua. Batas masa semakan antara bacaan: 8 saat, read timeout sumber 3 saat (bukan jaminan tempoh mutlak). SABR, HLS, live, DRM dan format lain tidak mendapat prefix cache. Jika prefetched format tidak digunakan atau URL/representasi berbeza, laluan biasa kekal.
- Kerja speculative dibatalkan apabila pemain pause/buffering, video berubah atau engine release. Tidak mengubah mod autoplay akhir video asal, Up/Down, pemain normal, Child Mode, atau dasar penapisan.

## Ujian sebenar di TV
1. Buka Home, fokus Shorts dengan remote: tidak sepatutnya bermula sehingga OK. Tekan OK: calon pertama mula dimainkan selepas semakan. Back: kembali tanpa dibuka semula. Klik Shorts lagi: mula sekali lagi.
2. Tekan Down selepas beberapa saat, kemudian Up; bandingkan masa mula berbanding binaan sebelumnya. Uji juga tekan Down dengan cepat, sambungan perlahan dan penghujung kumpulan. Tiada jaminan sifar buffering.
3. Uji video biasa, akaun, tab lain, pause, kawalan pemain, Picture-in-Picture dan Home. Uji Shorts selepas cache Android dikosongkan. Jika ada ralat, simpan build.log/logcat. Jangan gunakan kandungan tidak sesuai sebagai ujian di TV; gunakan ujian sintetik penapis.

## Pengesahan tempatan
- Parse sintaks Java 5/5 melalui JavacTask.parse (bukan type check/compile Android).
- Ujian ContentSafetyPolicy asal 23/23; BuntalShortsMetrics asal 12/12. Ujian ini tidak menguji cache, autoplay, atau rangkaian.
- Kompilasi Android penuh belum dibuat: dua submodul tiada kandungan, SDK tidak tersedia di persekitaran ini. Tiada ukuran latency/RAM atau pengesahan sifar buffering. Simpan APK yang berfungsi sebagai sandaran.
