# Buntal TV 33.01 — Release Candidate 1 (RC1 / Preview 10)

Asas: Build Kit 33.01 + Cumulative Performance Hotfix 9.1 + Hotfix 9.2, yang disahkan berfungsi oleh pengguna. Terapkan ZIP ini pada repository sedia ada selepas 9.2. Simpan APK dan commit 9.2 sebagai sandaran.

## Perubahan
- Tema launch khusus SplashActivity dengan wordmark tempatan dan layout loading. Tiada masa menunggu buatan atau permintaan rangkaian baharu; skrin permulaan sistem menunjukkan logo, dan spinner boleh muncul apabila Activity dilukis. Android mungkin mengendalikan sendiri splash untuk pelancaran warm dan versi Android baharu.
- Auto-next ketika Short tamat, menggunakan laluan pemilihan Short yang sama dengan butang Down serta semakan metadata/prebuffer asal. Melangkau video biasa, live, upcoming dan kandungan yang ditolak. Jika tiada Short layak, berhenti atau cuba sambungan halaman sedia ada (timeout 8 saat). Tidak mengubah mod ulang video biasa; Short mengutamakan auto-next berbanding repeat-one asal. Fungsi ini hanya ditambah untuk pemain foreground bukan embed/PIP, dan tidak mengatasi Child Mode atau finishOnEnded.
- Leveling audio PCM16 mono/stereo dengan tetingkap kira-kira 20 ms, sasaran RMS kira-kira -18 dBFS, gain maksimum 1.4x (kira-kira +2.9 dB), pengurangan gain bagi audio kuat dan limiter puncak sebelum kelantangan pemain/sistem. Bukan pengukuran LUFS atau normalisasi menyeluruh. Passthrough Dolby/DTS, surround, PCM float dan format yang memintas pemproses tidak dinormalisasi. Tiada perubahan kelantangan sistem atau encoder; ujian beban CPU KM2 diperlukan.
- Continue Watching menggunakan sehingga 12 rekod lokal profil aktif daripada VideoStateService, video sekurang-kurangnya 60 saat, ditonton sekurang-kurangnya 10 saat, baki sekurang-kurangnya 10 saat dan kemajuan kurang 95%. Skip live, upcoming, Shorts yang dapat dikenal pasti, tajuk kosong, kandungan ditolak dan saluran disekat. Baris dipasang di bawah Featured (jika ada), dikemas kini ketika Home dimuat atau kembali dari pemain. Tiada panggilan feed baru. Rekod lama mungkin tidak menyimpan semua penanda Shorts/privasi; ini bukan pembersihan retroaktif. Baris disembunyikan apabila History dinyahaktifkan atau akaun dikunci; sesi incognito baharu dan remote dengan history disabled tidak menyimpan position baharu. Ini juga mengubah tingkah laku resume lokal untuk sesi tersebut.

## Pemasangan (Termux)
```bash
cd ~/BuntalBuild/SmartTube-master
git status
unzip -o ~/storage/downloads/Buntal_TV_33.01_Release_Candidate_1.zip
git add .
git commit -m "Buntal TV RC1 splash shorts audio resume"
git push origin main
gh workflow run build-buntal.yml --ref main
```

## Pengesahan
- Safety Engine: 57/57. Shorts metrics: 12/12. RC audio dan resume: 25/25 (JVM; AudioProcessor dan BaseAudioProcessor sebenar, stub konstanta dan anotasi Android).
- Pemeriksaan parser Java dan struktur XML. Bukan kompilasi Android. Build Kit menjalankan ketiga-tiga suite sebelum Gradle.
- Ujian TV: cold/warm launch, logo/spinner, Home, Featured, buka video biasa dan keluar sebelum tamat, sambung dari Continue Watching, habiskan video dan pastikan kad hilang, tukar profil, uji Short tamat/Down/Up/Back, cuba audio PCM stereo dengan perbezaan aras, semak audio sync dan buffering. Pastikan semua fungsi keselamatan kekal.
- Tidak ada Android SDK atau ujian MECOOL KM2 dalam persekitaran ini. Sahkan prestasi sebelum label 1.0 Stable.
