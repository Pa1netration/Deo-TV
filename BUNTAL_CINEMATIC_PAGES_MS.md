# Buntal TV 33.01 — UI Preview 7: Cinematic Pages

## Baseline
UI Preview 6 (Shorts Autoplay & Smart Prebuffer) dan semua patch sebelum itu diterima berdasarkan laporan pengguna bahawa semua berjalan baik pada TV. Ini bukan pensijilan bebas atau ujian menyeluruh pada semua peranti. Patch ini disediakan daripada Build Kit yang ditindih dengan enam ZIP patch mengikut turutan asal.

## Perubahan
- Search: medan carian memenuhi ruang antara orb mikrofon dan kumpulan utiliti; bingkai merah, teks lebih besar, orb gelap/merah. Kad hasil video biasa memakai gaya Cinematic dan tajuk baris lebih besar. Mekanisme input, carian suara, penapis carian, pemuatan dan pagination asal dikekalkan.
- Kids: gaya kad video biasa dan tajuk kategori Cinematic, sudut membulat. Sumber data asal, tindakan, dan turutan tidak diubah. Featured Banner kekal khusus untuk Home.
- History: kad video biasa dengan gaya Cinematic dan sudut membulat; sejarah dan tindakan asal dikekalkan. Tidak menambah sejarah palsu atau menggantikan keperluan akaun.
- Settings: kad 180 x 112 dp dengan ikon, tajuk sehingga dua baris, garis fokus putih dan keadaan pilihan beraksen merah; bilangan kolum menggunakan pembantu grid asal dan minimum satu. Tindakan menu dan pemeriksaan password tetapan asal dikekalkan. Dialog tetapan terperinci belum dirombak.
- Pemain, prebuffer, autoplay, penapis kandungan dan sumber feed tidak diubah. Kad Shorts tidak diubah.

## Ujian setempat
- 23/23 ujian peraturan penapis asal lulus.
- 12/12 ujian logik ruang sisi/progress Shorts asal lulus.
- 8 fail Java lulus JavacTask.parse (--release 8), bukan semakan jenis atau kompilasi Android.
- 5 fail XML lulus semakan well-formedness.
- 2552 fail Java/XML baseline dibandingkan dengan ZIP sumber berlapis: tiada perubahan tidak dirancang. Tiada perubahan pada common, playback atau safety.
- Android SDK dan kebergantungan submodul penuh tidak tersedia di sini. APK belum dikompilasi; pengukuran prestasi dan ujian Android TV belum dilakukan.

## Pemasangan patch
Dari root repository SmartTube-master (Preview 6), ekstrak ZIP dengan unzip -o, semak git diff, commit dan push, kemudian jalankan build-buntal.yml. Simpan APK stabil sebelum memasang binaan baru.

## Ujian penerimaan di TV
1. Search: masukkan carian biasa, carian suara jika peranti menyokong, buka penapis carian, uji pilihan video dan Back. Semak medan tidak bertindih dengan ikon.
2. Kids: semak kategori, kad, fokus kiri/kanan dan scroll; buka video. Pastikan tiada Featured tambahan di Kids.
3. History: semak sejarah sebenar, progress dan tindakan asal. History mungkin memerlukan akaun sebagaimana versi asal.
4. Settings: semua kategori boleh dipilih, fokus mudah dilihat, teks panjang tidak bertindih; semak perlindungan password tetapan asal jika telah ditetapkan.
5. Regression: Home Featured scroll, pemain biasa, Shorts autoplay/Up/Down/Back, penapisan sedia ada.

Fasa selepas Preview 7: Safety Engine 2.0. Jangan anggap penapis metadata sebagai jaminan keselamatan visual.
