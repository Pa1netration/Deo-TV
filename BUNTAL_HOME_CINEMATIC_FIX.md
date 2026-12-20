# Buntal TV 33.01 — Home Fix + Cinematic Home Preview

Overlay untuk repository SmartTube-master daripada Build Kit 33.01. Mengandungi 6 fail Java diubah dan fail Leanback Navigation Fix terdahulu (tidak diubah). Ekstrak di akar repository, commit dan push; jalankan workflow build-buntal.yml yang sama. Nama APK keluaran kekal seperti sebelumnya.

## Home
- Mula dengan Home bagi pelancaran baharu. Cuba getHomeObserve() dahulu, tanpa memerlukan login di peringkat UI. Jika tiada kumpulan yang lulus penapis atau feed gagal, cuba getKidsHomeObserve(). Data fallback masih melalui VideoGroup.from dan penapis keselamatan asal. Tiada kandungan contoh atau manipulasi umur akaun.
- Jika kedua-duanya gagal, papar Retry, bukan Sign In. Fallback tidak menjamin sumber YouTube tersedia. Logcat tag BrowsePresenter mencatat ralat feed.
- Tajuk baris sebenar dikekalkan; label Kids & Learning digunakan untuk baris fallback yang tidak bertajuk/generik.

## UI
- Nama dan maskot Buntal TV, ikon tab, header gelap, pilihan merah.
- Featured dengan sehingga 4 video unik daripada kumpulan Home yang lulus penapis; carousel manual, bukan autoplay. Watch Now menggunakan laluan main balik asal, Details membuka menu video asal. Tiada butiran resolusi atau sinopsis rekaan.
- Baris Leanback dikekalkan; Home menggunakan kad bulat, tajuk dua baris, teks lebih jelas dan outline fokus. Tajuk baris lebih besar. Tiada perubahan pada pemuat thumbnail dan pemain asal.
- Tema dan baris sebenar bergantung pada data perkhidmatan. Ini belum redesign penuh semua skrin dan belum jaminan prestasi TV.

## Ujian
- 23/23 ujian unit penapis sedia ada lulus.
- Java parser: 7 fail lulus sintaks (bukan type check/compile Android).
- Fail ContentSafetyPolicy, Video, VideoGroup dan Leanback Navigation Fix disemak sama byte-for-byte dengan versi terdahulu.
- Ujian build GitHub, main balik, feed, carousel, fokus D-pad, prestasi dan keserasian Android belum dijalankan di sini.

## Uji selepas build
1. Home tanpa login: semak kandungan atau Retry. 2. Tukar tab berulang kali. 3. Pilih titik Featured, Watch Now dan Details. 4. Uji thumbnail dan remote. 5. Jika gagal, simpan build.log atau logcat (buang token/ID akaun).
