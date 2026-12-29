package de.geld.app;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

@CapacitorPlugin(name = "LiveUpdate")
public class LiveUpdatePlugin extends Plugin {
  // Version des Android-Teils. Muss zu NATV in der index.html passen.
  static final int NAT = 27;

  private SharedPreferences up() { return getContext().getSharedPreferences("geld_update", Context.MODE_PRIVATE); }
  private SharedPreferences cap() {
    return getContext().getSharedPreferences(com.getcapacitor.plugin.WebView.WEBVIEW_PREFS_NAME, Context.MODE_PRIVATE);
  }

  @Override
  public void load() {
    try { del(new File(getContext().getCacheDir(), "upd")); } catch (Exception ignored) {}
    if (up().getBoolean("pending", false)) {
      up().edit().putBoolean("pending", false).putInt("v", 0).commit();
      cap().edit().putString(com.getcapacitor.plugin.WebView.CAP_SERVER_PATH, "").commit();
      try { getBridge().setServerAssetPath("public"); } catch (Exception ignored) {}
    }
  }

  private static void del(File f) {
    File[] c = f.listFiles();
    if (c != null) for (File x : c) del(x);
    f.delete();
  }

  @PluginMethod
  public void info(PluginCall call) {
    JSObject o = new JSObject();
    o.put("nat", NAT);
    o.put("live", up().getInt("v", 0));
    call.resolve(o);
  }

  @PluginMethod
  public void ok(PluginCall call) {
    up().edit().putBoolean("pending", false).apply();
    String curPath = cap().getString(com.getcapacitor.plugin.WebView.CAP_SERVER_PATH, "");
    File[] fs = new File(getContext().getFilesDir(), "live").listFiles();
    if (fs != null) for (File f : fs) if (curPath == null || !f.getAbsolutePath().equals(curPath)) del(f);
    call.resolve();
  }

  @PluginMethod
  public void get(PluginCall call) {
    final String url = call.getString("url");
    new Thread(() -> {
      try {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(10000);
        h.setReadTimeout(30000);
        h.setUseCaches(false);
        h.setRequestProperty("Cache-Control", "no-cache");
        int code = h.getResponseCode();
        if (code != 200) { call.reject("HTTP " + code); return; }
        InputStream in = h.getInputStream();
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
        in.close();
        JSObject o = new JSObject();
        o.put("data", b.toString("UTF-8"));
        call.resolve(o);
      } catch (Exception e) {
        call.reject(String.valueOf(e.getMessage()));
      }
    }).start();
  }

  @PluginMethod
  public void install(PluginCall call) {
    String html = call.getString("html");
    Integer v = call.getInt("v", 0);
    if (html == null || !html.contains("const APPV=") || !html.contains("</html>")) { call.reject("invalid"); return; }
    try {
      final File d = new File(new File(getContext().getFilesDir(), "live"), "v" + v);
      d.mkdirs();
      FileOutputStream o = new FileOutputStream(new File(d, "index.html"));
      o.write(html.getBytes("UTF-8"));
      o.close();
      up().edit().putBoolean("pending", true).putInt("v", v).commit();
      cap().edit().putString(com.getcapacitor.plugin.WebView.CAP_SERVER_PATH, d.getAbsolutePath()).commit();
      call.resolve();
      getBridge().executeOnMainThread(() -> getBridge().setServerBasePath(d.getAbsolutePath()));
    } catch (Exception e) {
      call.reject(String.valueOf(e.getMessage()));
    }
  }

  @PluginMethod
  public void reset(PluginCall call) {
    up().edit().putBoolean("pending", false).putInt("v", 0).commit();
    cap().edit().putString(com.getcapacitor.plugin.WebView.CAP_SERVER_PATH, "").commit();
    call.resolve();
    getBridge().executeOnMainThread(() -> getBridge().setServerAssetPath("public"));
  }

  // ---- APK-Update direkt in der App: laden, prüfen, Android-Installationsdialog öffnen ----
  private File apkFile() { return new File(new File(getContext().getCacheDir(), "upd"), "geld-app.apk"); }

  private static long vcode(PackageInfo p) {
    return Build.VERSION.SDK_INT >= 28 ? p.getLongVersionCode() : p.versionCode;
  }

  @PluginMethod
  public void apk(PluginCall call) {
    final String url = call.getString("url");
    new Thread(() -> {
      try {
        File f = apkFile();
        f.getParentFile().mkdirs();
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setInstanceFollowRedirects(true);
        h.setConnectTimeout(15000);
        h.setReadTimeout(60000);
        h.setUseCaches(false);
        int code = h.getResponseCode();
        if (code != 200) { call.reject("HTTP " + code); return; }
        long len = h.getContentLength();
        InputStream in = h.getInputStream();
        FileOutputStream out = new FileOutputStream(f);
        byte[] buf = new byte[65536];
        long done = 0; int n, last = -1;
        while ((n = in.read(buf)) > 0) {
          out.write(buf, 0, n);
          done += n;
          if (len > 0) {
            int p = (int) (done * 100 / len);
            if (p != last) { last = p; JSObject e = new JSObject(); e.put("p", p); notifyListeners("apkProgress", e); }
          }
        }
        out.close(); in.close();
        PackageManager pm = getContext().getPackageManager();
        PackageInfo neu = pm.getPackageArchiveInfo(f.getAbsolutePath(), 0);
        PackageInfo alt = pm.getPackageInfo(getContext().getPackageName(), 0);
        if (neu == null || !getContext().getPackageName().equals(neu.packageName)) { f.delete(); call.reject("invalid"); return; }
        if (vcode(neu) <= vcode(alt)) { f.delete(); call.reject("notnewer"); return; }
        startInstall(call);
      } catch (Exception e) {
        call.reject(String.valueOf(e.getMessage()));
      }
    }).start();
  }

  @PluginMethod
  public void apkInstall(PluginCall call) {
    if (!apkFile().exists()) { call.reject("nofile"); return; }
    startInstall(call);
  }

  private void startInstall(PluginCall call) {
    Context ctx = getContext();
    JSObject o = new JSObject();
    if (Build.VERSION.SDK_INT >= 26 && !ctx.getPackageManager().canRequestPackageInstalls()) {
      Intent s = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.getPackageName()));
      s.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      ctx.startActivity(s);
      o.put("state", "perm");
      call.resolve(o);
      return;
    }
    Uri u = ApkProvider.getUriForFile(ctx, ctx.getPackageName() + ".geldapk", apkFile());
    Intent i = new Intent(Intent.ACTION_VIEW);
    i.setDataAndType(u, "application/vnd.android.package-archive");
    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
    ctx.startActivity(i);
    o.put("state", "started");
    call.resolve(o);
  }

  @PluginMethod
  public void open(PluginCall call) {
    try {
      Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(call.getString("url")));
      i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      getContext().startActivity(i);
      call.resolve();
    } catch (Exception e) {
      call.reject(String.valueOf(e.getMessage()));
    }
  }
}
