# SmartTube Safety Edition — Laporan audit dan modifikasi

**Asas:** SmartTube 33.01 (versionCode 2491), daripada ZIP yang dibekalkan.  
**Versi modifikasi:** 33.01-safety.1.  
**Status:** Prototaip kod sumber; belum dibina menjadi APK dan belum diuji pada Android TV.

## 1. Skop dan seni bina

Audit ini menggunakan fail asal yang dibekalkan, bukan versi repositori awam yang mungkin berbeza. `smarttubetv` mengandungi aplikasi Android TV dan presenter kad; `common` mengandungi model video, presenter, pengawal main balik, tetapan dan pengurusan perkhidmatan. ExoPlayer Amazon berada di `exoplayer-amzn-2.10.6`. `MediaServiceCore` dan `SharedModules` ialah Git submodule yang kosong dalam arkib asal. `settings.gradle` memerlukan skrip Gradle daripada kedua-duanya. Oleh itu, pelaksanaan dalaman API YouTube dan keserasian binaan penuh tidak dapat diaudit daripada arkib ini.

## 2. Penemuan dan perubahan

| Laluan | Penemuan asal | Perubahan |
|---|---|---|
| Sekatan perkhidmatan | `VideoLoaderController` membenarkan video terhad apabila Child Mode tidak aktif. | `allowRestrictedVideos(false)` pada permulaan aplikasi dan sebelum metadata/format main balik. |
| Pengumpulan video | `VideoGroup` menapis saluran tertentu dan cadangan yang sudah ditonton, bukan risiko berdasarkan teks. | Semakan `Video.isContentBlocked()` bagi penambahan biasa, kumpulan daripada senarai dan sambungan kumpulan. |
| Carian | `SearchPresenter` menyerahkan teks carian kepada perkhidmatan. | Pertanyaan berisiko dihentikan, hasil lama dikosongkan dan autoplay carian dibatalkan. |
| Cadangan kata carian | `MediaServiceSearchTagProvider` menukar semua tag kepada objek paparan. | Pertanyaan berisiko dan tag berisiko ditapis. |
| Tindakan video | `VideoActionPresenter` membuka video, saluran dan playlist. | Item berisiko ditolak sebelum tindakan. |
| Main balik | `PlaybackPresenter` dan `VideoLoaderController` membuka video berdasarkan ID, termasuk yang dibuka daripada luar. | Penapis awal, semakan metadata daripada perkhidmatan, padanan ID, semakan format, penolakan apabila metadata/format gagal, dan pemeriksaan token permintaan sebelum menggunakan hasil. |
| Pratonton | `ComplexImageView` boleh membuka pratonton imej bergerak atau pemain terbenam. | Laluan mula pratonton dinyahaktifkan. |
| Thumbnail | `VideoCardPresenter` memuatkan thumbnail jauh termasuk fallback. | Imej tempatan `card_placeholder` untuk kad video biasa, termasuk subkelas Tiny dan Shorts. Artwork pada media controls Android turut tidak ditetapkan. |
| Bahasa | Tiada mesej penapis tempatan. | Mesej English dan Bahasa Melayu. |

## 3. Peraturan dan urutan main balik

`ContentSafetyPolicy.java` ialah kelas Java bebas daripada Android. Ia menormalkan Unicode (NFKD), huruf besar/kecil, aksen dan beberapa pemisah, kemudian memadankan petunjuk risiko teks Bahasa Melayu, Indonesia dan Inggeris. Sempadan perkataan mengurangkan sesetengah padanan palsu. `Video.isContentBlocked()` menyemak tajuk asal dan yang diubah, tajuk sekunder, deskripsi, kategori, pengarang, lencana dan pertanyaan carian.

Bagi permintaan main balik, `VideoLoaderController` meminta metadata berdasarkan video ID terlebih dahulu. Respons perlu mempunyai ID yang sama dan tajuk yang mengandungi huruf atau nombor, serta tidak mempunyai padanan risiko. Selepas itu, maklumat format diperiksa: format yang dilaporkan tidak boleh dimainkan atau yang mempunyai petunjuk risiko tidak dibuka. Ralat, respons kosong atau had masa 20 saat menghentikan cubaan main balik tanpa kembali kepada laluan asal yang tidak diperiksa. Callback diproses pada main thread Android dan diikat kepada permintaan/pemain/video yang sama. Ini ialah keputusan reka bentuk fail-closed, bukan pengesahan umur sebenar atau jaminan kandungan selamat.

## 4. Ujian yang benar-benar dijalankan

- Kelas `ContentSafetyPolicy` dikompilasi dengan `javac` (sasaran Java 8) dan dijalankan melalui `safety-tests/run.sh`. Semua 18 ujian sintetik lulus. Ujian meliputi teks neutral, penanda umur, Unicode, huruf besar/kecil, tanda baca, istilah klasifikasi Melayu/Indonesia, sempadan perkataan, metadata kosong, dan pemeriksaan beberapa medan. Tiada video sebenar diperlukan.
- 13 fail Java (12 fail sumber yang diubah/ditambah dan satu fail ujian) berjaya diparse oleh parser JDK. Ini hanya pengesahan sintaks, bukan semakan jenis penuh.
- Kedua-dua fail sumber XML mesej boleh diparse.
- Semakan statik menunjukkan tiga panggilan `allowRestrictedVideos` dalam modul yang diperiksa kini menggunakan nilai `false`.
- Ujian Gradle, lint Android, APK, pemasangan TV, prestasi dan integrasi YouTube **belum dijalankan**. SDK Android tidak tersedia dalam persekitaran ini dan kedua-dua submodule wajib kosong.

## 5. Batasan dan risiko baki

1. Penapis ini heuristik teks, bukan AI analisis video. Kandungan yang tidak dilabel dengan tepat, bahasa lain, imej saluran, kandungan dalam video, audio, komen, dan live chat mungkin masih tidak ditapis. Hanya laluan thumbnail kad video biasa, artwork media controls dan pratonton bergerak yang dinyatakan di atas diubah; bukan semua imej dalam aplikasi.
2. Video pendidikan, berita, kesihatan, dokumentari dan topik dewasa yang sah mungkin turut tersekat. Video tanpa metadata yang boleh diperiksa atau masalah rangkaian juga tidak boleh dimainkan. Semakan tambahan boleh menyebabkan masa mula main balik meningkat dan mungkin menjejaskan live atau playlist tertentu.
3. `allowRestrictedVideos(false)` ialah API sedia ada; pelaksanaan sebenar dalam submodule tidak disertakan. Tidak boleh mengesahkan kesan terhadap perkhidmatan YouTube tanpa binaan dan ujian integrasi.
4. Child Mode asal masih mempunyai tetapan berasingan. Penapis baharu tidak bergantung pada suis itu. Tiada sistem PIN baharu, pengelas AI, senarai putih saluran atau pengurusan peranti pada peringkat OS.
5. Kemas kini rasmi boleh menggantikan binaan modifikasi; setiap keluaran baharu perlu diaudit, digabung dan diuji semula. Jangan abaikan kemas kini keselamatan. ID aplikasi asal tidak ditukar, jadi pemasangan di atas versi sedia ada bergantung pada tandatangan APK dan polisi Android.

## 6. Langkah binaan dan penerimaan yang masih diperlukan

Gunakan salinan repositori Git asal pada commit yang sepadan dengan ZIP dan pulihkan **versi tepat** `SharedModules` dan `MediaServiceCore` yang direkodkan oleh commit itu. Arkib ini tidak mempunyai `.git` dan tidak merekodkan SHA gitlink, maka `git submodule update --init --recursive` tidak boleh dijalankan terus terhadap ZIP ini. Jangan memilih cabang terkini secara rawak kerana API boleh berbeza. Patch yang disediakan boleh digunakan pada sumber sepadan.

Workflow CI asal menggunakan JDK 17, checkout dengan submodule recursive, dan arahan `./gradlew lintStbetaRelease` serta `./gradlew clean assembleStbetaRelease`. Pasang Android SDK mengikut konfigurasi projek lengkap dan gunakan proses penandatanganan yang sah. Untuk mengulang ujian Java bebas Android: `sh safety-tests/run.sh`.

Sebelum menganggap binaan sesuai untuk penggunaan keluarga, uji pada emulator atau Android TV sebenar menggunakan video ujian neutral dan metadata sintetik: carian teks dan suara, Home, Shorts, hasil carian, sambungan halaman, playlist, autoplay, pautan langsung, casting, penukaran video pantas, kegagalan metadata dan timeout. Sahkan tiada audio atau frame dipaparkan sebelum keputusan penapis, tiada crash, kad yang dibenarkan boleh dipilih dan tetapan Child Mode tidak mematikan penapis. Untuk perlindungan yang lebih kuat, pertimbangkan senarai putih saluran yang disemak penjaga dan kawalan peranti pada peringkat OS.
