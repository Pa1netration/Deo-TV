package com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.net.Uri;
import android.os.Build;
import androidx.core.content.FileProvider;
import org.json.JSONObject;
import java.io.*;
import java.net.URL;
import javax.net.ssl.HttpsURLConnection;
import java.security.MessageDigest;
import java.util.TreeSet;

/** Independent update transport. No account tokens or signing keys are stored here. */
final class DeoUpdateClient {
    private static final String ID = "org.deotv.stable";
    private static final String BASE = "https://github.com/Pa1netration/Deo-TV/releases/";
    private static final long MAX_APK = 300L * 1024 * 1024;
    static final class Release {
        final int code; final String name, sha, notes, url; final long size;
        Release(JSONObject j) throws Exception {
            if (j.getInt("schema") != 1 || !ID.equals(j.getString("package"))) throw new IOException("Invalid update identity");
            code = j.getInt("versionCode"); name = j.getString("versionName");
            sha = j.getString("sha256"); size = j.getLong("size"); notes = j.getString("notes");
            if (code <= 0 || !name.matches("[0-9]+(?:\\.[0-9]+){1,3}") || !sha.matches("[0-9a-f]{64}") || size <= 0 || size > MAX_APK || notes.length() > 12000) throw new IOException("Invalid update metadata");
            url = BASE + "download/build-" + code + "/Deo_TV_" + name + "_release_universal.apk";
        }
    }
    private static HttpsURLConnection open(String address) throws Exception {
        URL url = new URL(address);
        for (int i=0;i<6;i++) {
            String host = url.getHost();
            if (!"https".equals(url.getProtocol()) || url.getUserInfo()!=null || (url.getPort()!=-1 && url.getPort()!=443) || !(host.equals("github.com") || host.equals("release-assets.githubusercontent.com") || host.equals("objects.githubusercontent.com"))) throw new IOException("Unexpected update host");
            HttpsURLConnection c = (HttpsURLConnection)url.openConnection();
            c.setInstanceFollowRedirects(false); c.setConnectTimeout(15000); c.setReadTimeout(30000);
            c.setUseCaches(false); c.setRequestProperty("Accept-Encoding", "identity");
            try {
                int status = c.getResponseCode();
                if (status == 200) return c;
                if (status == 301 || status == 302 || status == 303 || status == 307 || status == 308) {
                    String location = c.getHeaderField("Location");
                    if (location == null) throw new IOException("Missing redirect");
                    url = new URL(url,location);
                } else throw new IOException("Update server HTTP " + status);
            } catch (Exception e) { c.disconnect(); throw e; }
            c.disconnect();
        }
        throw new IOException("Too many redirects");
    }
    static Release check() throws Exception {
        HttpsURLConnection c = open(BASE + "latest/download/update.json");
        try (InputStream in = c.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] b = new byte[4096]; int n;
            while ((n=in.read(b))!=-1) { if (out.size()+n>65536) throw new IOException("Metadata too large"); out.write(b,0,n); }
            return new Release(new JSONObject(out.toString("UTF-8")));
        } finally { c.disconnect(); }
    }
    static long code(PackageInfo info) { return Build.VERSION.SDK_INT >= 28 ? info.getLongVersionCode() : info.versionCode; }
    static long installedCode(Context c) throws Exception { return code(c.getPackageManager().getPackageInfo(ID,0)); }
    private static String hex(byte[] bytes) { StringBuilder s = new StringBuilder(); for(byte b:bytes) s.append(String.format(java.util.Locale.US,"%02x",b & 255)); return s.toString(); }
    private static TreeSet<String> certs(PackageInfo p) throws Exception {
        Signature[] sig = Build.VERSION.SDK_INT >= 28 ? (p.signingInfo == null ? null : p.signingInfo.getApkContentsSigners()) : p.signatures;
        if (sig == null || sig.length == 0) throw new IOException("No APK signer");
        TreeSet<String> result = new TreeSet<>();
        for(Signature s:sig) result.add(hex(MessageDigest.getInstance("SHA-256").digest(s.toByteArray())));
        return result;
    }
    private static void verify(Context c, File f, Release r) throws Exception {
        PackageManager pm=c.getPackageManager();
        int flags=Build.VERSION.SDK_INT >= 28 ? PackageManager.GET_SIGNING_CERTIFICATES : PackageManager.GET_SIGNATURES;
        PackageInfo current=pm.getPackageInfo(ID,flags), next=pm.getPackageArchiveInfo(f.getAbsolutePath(),flags);
        if(next==null || !ID.equals(next.packageName) || code(next)!=r.code || code(next)<=code(current) || !r.name.equals(next.versionName) || !certs(current).equals(certs(next))) throw new IOException("APK identity, version or signing certificate mismatch");
    }
    interface DownloadObserver {
        boolean cancelled();
        void progress(long received, long size);
        void verifying();
    }
    private static void checkCancelled(DownloadObserver observer) throws IOException {
        if (observer.cancelled()) throw new java.io.InterruptedIOException("Update cancelled");
    }
    static File download(Context c, Release r, DownloadObserver observer) throws Exception {
        checkCancelled(observer);
        if (r.code <= installedCode(c)) throw new IOException("Update is not newer");
        File dir=new File(c.getCacheDir(),"deo-updates");
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("Cannot create update cache");
        File part=new File(dir,"update.part"), apk=new File(dir,"update.apk");
        if (part.exists() && !part.delete()) throw new IOException("Cannot clean partial update");
        if (apk.exists() && !apk.delete()) throw new IOException("Cannot clean previous update");
        if (dir.getUsableSpace() < r.size + 8*1024*1024) throw new IOException("Not enough free storage");
        HttpsURLConnection conn=open(r.url);
        boolean success=false;
        try {
            MessageDigest md=MessageDigest.getInstance("SHA-256"); long total=0;
            try (InputStream in=conn.getInputStream(); FileOutputStream out=new FileOutputStream(part)) {
                byte[] b=new byte[65536]; int n;
                while (true) {
                    checkCancelled(observer);
                    n=in.read(b);
                    checkCancelled(observer);
                    if(n==-1) break;
                    total+=n; if(total>r.size) throw new IOException("Unexpected APK size");
                    out.write(b,0,n); md.update(b,0,n);
                    observer.progress(total,r.size);
                }
            }
            checkCancelled(observer);
            observer.verifying();
            if(total!=r.size || !r.sha.equals(hex(md.digest()))) throw new IOException("APK checksum mismatch");
            if(!part.renameTo(apk)) throw new IOException("Cannot finalize APK");
            verify(c,apk,r); checkCancelled(observer); success=true; return apk;
        } finally { conn.disconnect(); part.delete(); if(!success) apk.delete(); }
    }
    static void install(Context c, File f) {
        Uri uri=FileProvider.getUriForFile(c,ID+".deo-updates",f);
        Intent i=new Intent(Intent.ACTION_INSTALL_PACKAGE).setDataAndType(uri,"application/vnd.android.package-archive");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        c.startActivity(i);
    }
}
