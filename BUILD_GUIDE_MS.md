# Buntal TV 33.01 — Build Kit

Binaan APK belum berjaya dijalankan dalam persekitaran asal (Gradle gagal kerana DNS; SDK dan dua submodul tiada). Kit ini menyediakan cara percubaan binaan yang boleh diulang, bukan APK siap.

## GitHub Actions (manual)
1. Cipta repository sendiri, sebaiknya private. Ekstrak ZIP dan masukkan semua kandungan folder SmartTube-master ke akar repository (termasuk .github/workflows dan fail tersembunyi lain). Gunakan git di komputer untuk memuat naik semua fail.
2. Buka Actions > Build Buntal TV 33.01 debug APK > Run workflow. Workflow hanya berjalan apabila dimulakan secara manual.
3. Selepas run selesai, buka Artifacts > Buntal-TV-33.01-build-result. Jika binaan lulus, folder hasil mengandungi APK universal debug, SHA256 dan log; jika gagal, periksa build.log.

## Binaan tempatan (Linux atau WSL dengan Android SDK Linux)
Sediakan JDK 17, git, Android SDK command line tools dan sambungan internet. Terima lesen SDK dengan sdkmanager --licenses. Tetapkan ANDROID_HOME ke folder SDK. Jalankan dari folder SmartTube-master: `bash build-buntal.sh`. SDK/NDK tambahan mungkin perlu dipasang melalui SDK Manager mengikut constants.gradle daripada submodul dan ralat Gradle. Skrip tidak menggantikan submodul dengan versi master terkini; ia mengambil commit asal daripada komen ZIP (03e17e30a205fd6abb7cbfd99131d5191c22b0f8), kemudian submodul rekursif mengikut commit tersebut. Ia gagal dengan jelas jika commit itu tidak boleh diperoleh. Binaan dilakukan dalam folder sementara; hasil disalin ke buntal-output jika berjaya.

## Batasan
Workflow dan skrip belum diuji secara end-to-end. Kod sumber prototaip dikekalkan, kecuali workflow GitHub lama digantikan dengan workflow manual baharu untuk mengelak tindakan automatik tidak berkaitan. APK debug akan menggunakan sijil debug mesin binaan, bukan sijil modifikasi lama. ID aplikasi stable asal dikekalkan; jangan anggap ia boleh dikemas kini terus di atas APK sebelumnya. Uji pada peranti ujian. Penapis metadata tidak menjamin semua kandungan berisiko disekat. Tiada ukuran RAM/FPS sebenar.
