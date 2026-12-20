# Buntal TV 33.01 — Safety Engine 2.0 / Preview 8

Baseline: Build Kit 33.01 dengan Navigation Fix, Home Cinematic, Scroll & Shorts, Player, Shorts UI, Shorts Autoplay & Prebuffer dan Cinematic Pages diterapkan mengikut urutan. Preview 7 disahkan berjalan baik berdasarkan laporan pengguna, bukan ujian peranti oleh pembangun patch ini.

## Perubahan
- ContentSafetyPolicy: klasifikasi kategori umur, dewasa, pendidikan seksual dan keganasan; pengembangan padanan tiga bahasa dan variasi Unicode; padanan setiap medan secara berasingan; pengurangan kes tersalah sekat bagi istilah kekerasan bahan dalam konteks teknikal yang sempit. Peraturan keganasan eksplisit masih diperiksa secara bebas. Pendidikan seksual masih termasuk dalam polisi penapisan terdahulu; penapis ini bukan pengesahan umur atau penilaian nilai pendidikan sesuatu video.
- ChatController: semak mesej dan nama pengarang sebelum dipaparkan; log kandungan teks chat mentah dibuang. Senarai spam asal dikekalkan.
- CommentsPreferenceDialogFragment: tapis komen sebelum dipecah atau dipaparkan; kemas kini komen turut diperiksa. Elakkan pemuatan automatik tambahan apabila seluruh halaman disekat (komen seterusnya mungkin tidak dimuat secara automatik). Mekanisme dan paparan asal tidak diganti.
- Semua panggilan penapisan sedia ada, termasuk sebelum main balik, autoplay dan prebuffer Shorts, menggunakan ContentSafetyPolicy yang sama. Kod pemuatan video dan cache tidak diubah. Tiada suis penapis atau password baharu.

## Ujian tempatan
- 57/57 semakan polisi Java (23 asal + 34 tambahan).
- 12/12 semakan logik susun atur Shorts asal.
- 4 fail Java lulus parser javac; bukan pengesahan jenis/API Android.
- Kompilasi APK, pemuatan YouTube dan ujian komen/chat langsung belum dilakukan. Android SDK dan submodul tidak tersedia dalam persekitaran ujian tempatan.

## Penggunaan
Ekstrak ZIP patch di akar repository Preview 7, commit, push dan jalankan workflow build-buntal.yml seperti biasa. Simpan APK stabil dan commit Preview 7 sebagai sandaran.

## Ujian TV
1. Home, Kids, History dan carian biasa memaparkan video; Featured boleh scroll.
2. Mainkan video umum; periksa penapisan umur dan mesej apabila metadata tidak tersedia.
3. Buka Shorts, periksa autoplay, Up/Down dan prebuffer seperti sebelumnya.
4. Buka komen dan live chat pada video umum; periksa tiada crash dan komen biasa masih dapat dibaca.
5. Catat masalah penapisan berlebihan atau video yang tidak sesuai tanpa perlu membuka atau menonton kandungan tersebut.

## Batasan
Penapisan metadata tidak mengesan kandungan sebenar dalam gambar, video atau audio. Komen/chat berasaskan teks boleh terlepas daripada padanan. Senarai saluran diluluskan dan model AI visual tidak dilaksanakan. Model visual memerlukan sumber model berlesen, ujian ketepatan serta ukuran RAM/CPU pada TV sebenar sebelum integrasi. Tiada data pengguna dihantar kepada perkhidmatan klasifikasi luaran oleh patch ini.
