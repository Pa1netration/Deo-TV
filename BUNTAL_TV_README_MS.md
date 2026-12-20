# Buntal TV — prototaip sumber UI 33.01-buntal-ui.1

Asas: SmartTube-master-patched.zip versi sumber 33.01, bukan bytecode APK 32.99. Identiti pakej dan kredit huluan dikekalkan. Reka bentuk rujukan pengguna disertakan sebagai Buntal_TV_Design_Reference.png.

Perubahan prototaip:
- Nama paparan, ikon dan banner launcher menggunakan Buntal TV untuk varian main, stable, beta dan F-Droid.
- Bar navigasi mendatar dengan Home, Shorts, Kids, History, Settings; pilihan menggunakan ID bahagian sebenar. Bahagian ralat dan sekatan akaun asal tidak dipintas.
- Carian, carian suara dan akaun menggunakan presenter asal. Fokus D-pad menggunakan sempadan putih dan aksen merah, tanpa animasi kompleks tambahan.
- Panel Featured Home menggunakan video pertama yang lulus penapisan metadata daripada kumpulan sebenar; Watch Now dan Options menggunakan tindakan asal. Tiada video contoh direka-reka atau autoplay. Panel disembunyikan jika tiada data.
- Halaman mula Home; Kids digunakan sebagai fallback tetamu apabila sejarah kosong. History boleh memerlukan log masuk seperti asal.
- Pemuat thumbnail asal dipulihkan; gambar tidak dijamin bebas kandungan tidak sesuai. Pratonton bergerak yang dimainkan oleh ComplexImageView kekal dinyahaktifkan.
- Penapis metadata sumber asal kekal sentiasa aktif, dengan beberapa tambahan kategori keganasan dan pendidikan seksual. Ini bukan pemindahan satu-ke-satu daripada APK Safety Expanded. Penapis kata kunci mungkin tersalah sekat video pendidikan atau gagal mengenal pasti video tidak sesuai. Tiada analisis visual/audio.
- Kod pemain video tidak diubah dalam perubahan UI ini; perubahan penapis daripada ZIP asas masih ada, belum diuji pada peranti. Masalah crash/pemuatan versi sebelumnya belum disahkan selesai.

Pengesahan: 23 semakan unit peraturan Java lulus, 4 fail Java disemak sintaks oleh parser JDK (bukan pemeriksaan jenis/kompilasi Android). XML jenama disemak boleh diparse. Dua submodul MediaServiceCore dan SharedModules kosong dalam sumber yang diberi; Android SDK dan peranti ujian tidak tersedia. Tiada APK dibina. Tiada ukuran FPS, RAM atau latensi sebenar. Reka bentuk menggunakan bar atas dan satu panel featured; carousel berbilang slaid, efek glow lanjutan, susun atur kad yang benar-benar sepadan dengan mockup dan skrin pemain baharu belum dilaksanakan. Baris video menggunakan susunan sebenar yang disediakan oleh servis, bukan label kandungan rekaan.

Untuk pembinaan, pulihkan submodul yang sepadan dengan versi sumber, sediakan Android SDK dan jalankan proses binaan Gradle asal. Ujian integrasi disyorkan: pemasangan bersih, tetamu, akaun berdaftar, Home/Kids/Shorts/History, fokus remote, carian suara, main balik video biasa, cache thumbnail, sekatan metadata dan peranti RAM rendah. Nama pakej dikekalkan supaya tiada tuntutan bahawa ini aplikasi APK berasingan; konflik tandatangan mungkin berlaku jika dibina dengan sijil lain.
