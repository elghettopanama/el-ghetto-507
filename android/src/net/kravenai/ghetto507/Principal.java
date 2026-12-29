package net.kravenai.ghetto507;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.*;
import java.io.*;
import java.util.*;

/** El Ghetto 507, de Kraven AI Technology. Abre el juego que viene dentro de la app, a pantalla completa. */
public class Principal extends Activity {
  static final String CASA = "el-ghetto-507.app", INICIO = "https://" + CASA + "/index.html";
  static final int NATIVO = 2; // sube solo cuando una versión necesita cambios de la app misma, no del juego
  Paquete paq; boolean bajando; String sello = "", espera = "";
  WebView web; boolean visible, falta; long[] caidas = new long[3]; PermissionRequest pidiendo; ValueCallback<Uri[]> archivo;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b); requestWindowFeature(Window.FEATURE_NO_TITLE);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON | WindowManager.LayoutParams.FLAG_FULLSCREEN | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED);
    if (Build.VERSION.SDK_INT >= 28) try { WindowManager.LayoutParams p = getWindow().getAttributes(); p.getClass().getField("layoutInDisplayCutoutMode").setInt(p, 1); getWindow().setAttributes(p); } catch (Exception e) { }
    // 60 cuadros fijos: en pantallas de 90 y 120 Hz el juego queda parejo en vez de brincar entre velocidades
    { WindowManager.LayoutParams p = getWindow().getAttributes(); p.preferredRefreshRate = 60f; getWindow().setAttributes(p); }
    String l = ""; try { l = new String(Paquete.todo(getAssets().open("juego.txt")), Paquete.U8); } catch (Exception e) { }
    paq = new Paquete(new File(getFilesDir(), "paquete"), l, NATIVO); android.content.SharedPreferences q = getSharedPreferences("paquete", 0); int n = q.getInt("intentos", 0); paq.abre(n); q.edit().putInt("intentos", paq.act == paq.fija ? 0 : n + 1).commit();
    arma();
  }
  /** Crea la vista del juego. También se usa para levantarla otra vez si el teléfono la cierra por memoria mientras la app está minimizada. */
  void arma() { falta = false;
    try { web = new WebView(this); } catch (Exception e) { new AlertDialog.Builder(this).setMessage("Este celular no tiene Android System WebView. Actualízalo en Play Store y vuelve a abrir el juego.").show(); return; }
    if (Build.VERSION.SDK_INT >= 26) try { WebView.class.getMethod("setRendererPriorityPolicy", int.class, boolean.class).invoke(web, 2, false); } catch (Exception e) { }
    web.setBackgroundColor(Color.BLACK); web.setOverScrollMode(View.OVER_SCROLL_NEVER); web.setVerticalScrollBarEnabled(false); web.setHorizontalScrollBarEnabled(false); web.setHapticFeedbackEnabled(false); web.setLongClickable(false);
    web.setOnLongClickListener(new View.OnLongClickListener() { @Override public boolean onLongClick(View v) { return true; } });
    WebSettings s = web.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setDatabaseEnabled(true); s.setMediaPlaybackRequiresUserGesture(false); s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW); s.setAllowFileAccess(false); s.setAllowContentAccess(true); s.setSupportZoom(false); s.setTextZoom(100); s.setCacheMode(WebSettings.LOAD_NO_CACHE);
    web.addJavascriptInterface(new Puente(), "GhettoApp");
    web.setWebViewClient(new WebViewClient() {
      public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) { if (v == web) { web = null; pidiendo = null; } if (v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).removeView(v); v.destroy(); if (web != null) return true;
        long ya = SystemClock.elapsedRealtime(); if (caidas[0] > 0 && ya - caidas[0] < 90000) { new AlertDialog.Builder(Principal.this).setMessage("Al teléfono se le acabó la memoria. Cierra otras apps y vuelve a abrir el juego.").setPositiveButton("Entendido", null).show(); return true; }
        caidas[0] = caidas[1]; caidas[1] = caidas[2]; caidas[2] = ya; falta = true; if (visible) arma(); return true; }
      @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) { Uri u = r.getUrl(); return CASA.equals(u.getHost()) ? sirve(u.getPath(), r.getRequestHeaders()) : null; }
      public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { if (CASA.equals(r.getUrl().getHost())) return false; try { startActivity(new Intent(Intent.ACTION_VIEW, r.getUrl())); } catch (Exception e) { } return true; }
    });
    web.setWebChromeClient(new WebChromeClient() {
      @Override public void onPermissionRequest(final PermissionRequest p) { runOnUiThread(new Runnable() { @Override public void run() {
        boolean mic = false; for (String x : p.getResources()) if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(x)) mic = true;
        if (!mic || !CASA.equals(p.getOrigin().getHost())) { p.deny(); return; }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) p.grant(new String[]{PermissionRequest.RESOURCE_AUDIO_CAPTURE}); else { pidiendo = p; requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 7); } } }); }
      @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams f) { if (archivo != null) archivo.onReceiveValue(null); archivo = cb; try { Intent i = new Intent(Intent.ACTION_GET_CONTENT); i.addCategory(Intent.CATEGORY_OPENABLE); String[] t = f.getAcceptTypes(); i.setType(t != null && t.length > 0 && t[0].contains("/") ? t[0] : "*/*"); startActivityForResult(i, 8); } catch (Exception e) { archivo = null; return false; } return true; }
    });
    setContentView(web); completa(); web.loadUrl(INICIO);
  }
  class Puente { @JavascriptInterface public void salir() { runOnUiThread(new Runnable() { @Override public void run() { finishAndRemoveTask(); } }); } @JavascriptInterface public String version() { return paq.act.version; }
    /** El juego abrió bien: esta versión se queda. */
    @JavascriptInterface public void listo() { getSharedPreferences("paquete", 0).edit().putInt("intentos", 0).commit(); if (!bajando) paq.limpia(paq.act); }
    /** Baja la versión nueva sin salir del juego. El avance llega a window.avance(paso, hecho, total). */
    @JavascriptInterface public void actualiza(final String v) { if (bajando || tienda()) return; bajando = true; new Thread(new Runnable() { @Override public void run() { try { avisa("busca", 0, 0); Paquete.Lista l = paq.busca(v); if (l.nativo <= NATIVO) { paq.trae(l, avance("baja")); avisa("listo", 1, 1); } else { File f = new File(getCacheDir(), "nueva.apk"); if (f.length() != l.pesoApk) paq.baja(Paquete.REPO + v + "/El-Ghetto-507.apk", f, l.apk, l.pesoApk, new java.util.concurrent.atomic.AtomicLong(), avance("baja"), l.pesoApk); avisa("instala", 1, 1); instala(f); } } catch (Exception e) { String m = String.valueOf(e.getMessage()); avisa(m.contains("espacio") ? "espacio" : m.contains("cancelada") ? "cancela" : "mal", 0, 0); } bajando = false; } }).start(); }
    @JavascriptInterface public void cancela() { if (bajando) paq.para = true; }
    /** Abre la versión recién bajada: el juego vuelve a cargar, la app no se cierra. */
    @JavascriptInterface public void estrena() { runOnUiThread(new Runnable() { @Override public void run() { if (bajando || web == null) return; paq.abre(0); getSharedPreferences("paquete", 0).edit().putInt("intentos", 1).commit(); web.clearCache(true); web.loadUrl(INICIO); } }); }
    /** Si se instaló desde Play Store, las actualizaciones las maneja la tienda. */
    @JavascriptInterface public boolean tienda() { try { return "com.android.vending".equals(getPackageManager().getInstallerPackageName(getPackageName())); } catch (Exception e) { return false; } }
    /** Abre el navegador del teléfono: Google y Facebook no dejan entrar desde dentro de una app. */
    @JavascriptInterface public void abrir(final String u) { if (u == null || !(u.startsWith("https://") || u.startsWith("http://"))) return; runOnUiThread(new Runnable() { @Override public void run() { try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u)).addCategory(Intent.CATEGORY_BROWSABLE)); } catch (Exception e) { } } }); }
    /** Compartir la invitación a la sala por WhatsApp, mensajes o lo que tenga el teléfono. */
    @JavascriptInterface public void comparte(final String t) { if (t == null || t.length() > 600) return; runOnUiThread(new Runnable() { @Override public void run() { try { startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, t), "Invitar amigos")); } catch (Exception e) { } } }); }
    /** Partida a medias: se escribe al momento, aunque el teléfono cierre la app un segundo después. */
    @JavascriptInterface public void pon(String v) { if (v == null || v.length() < 60000) getSharedPreferences("partida", 0).edit().putString("vuelta", v == null ? "" : v).commit(); }
    @JavascriptInterface public String dame() { return getSharedPreferences("partida", 0).getString("vuelta", ""); } }

  void avisa(final String paso, final long a, final long b) { runOnUiThread(new Runnable() { @Override public void run() { if (web != null) web.evaluateJavascript("window.avance&&avance('" + paso + "'," + a + "," + b + ")", null); } }); }
  Paquete.Aviso avance(final String paso) { return new Paquete.Aviso() { long t; @Override public synchronized void va(long a, long b) { long y = SystemClock.elapsedRealtime(); if (y - t < 120 && a < b) return; t = y; avisa(paso, a, b); } }; }
  /** Solo cuando cambia la app misma: el teléfono instala encima y pide tocar "Actualizar" una vez. Desde Android 12, si la app ya se actualizó sola antes, ni eso. */
  void instala(final File f) throws Exception {
    if (Build.VERSION.SDK_INT >= 26 && !(Boolean) PackageManager.class.getMethod("canRequestPackageInstalls").invoke(getPackageManager())) { espera = f.getPath(); startActivity(new Intent("android.settings.MANAGE_UNKNOWN_APP_SOURCES", Uri.parse("package:" + getPackageName()))); return; }
    android.content.pm.PackageInstaller pi = getPackageManager().getPackageInstaller(); android.content.pm.PackageInstaller.SessionParams sp = new android.content.pm.PackageInstaller.SessionParams(android.content.pm.PackageInstaller.SessionParams.MODE_FULL_INSTALL); sp.setAppPackageName(getPackageName());
    if (Build.VERSION.SDK_INT >= 31) try { sp.getClass().getMethod("setRequireUserAction", int.class).invoke(sp, 2); } catch (Exception e) { }
    android.content.pm.PackageInstaller.Session s = pi.openSession(pi.createSession(sp)); OutputStream o = s.openWrite("juego", 0, f.length()); InputStream i = new FileInputStream(f); byte[] b = new byte[65536]; int n; while ((n = i.read(b)) > 0) o.write(b, 0, n); s.fsync(o); o.close(); i.close();
    sello = UUID.randomUUID().toString(); s.commit(android.app.PendingIntent.getActivity(this, 9, new Intent(this, Principal.class).setAction("instala").putExtra("sello", sello), 0x08000000 | (Build.VERSION.SDK_INT >= 31 ? 0x02000000 : 0)).getIntentSender()); s.close(); }
  boolean instalando(Intent i) { if (i == null || !"instala".equals(i.getAction())) return false; if (sello.isEmpty() || !sello.equals(i.getStringExtra("sello"))) return true; int e = i.getIntExtra(android.content.pm.PackageInstaller.EXTRA_STATUS, 1); if (e == android.content.pm.PackageInstaller.STATUS_PENDING_USER_ACTION) { Intent q = i.getParcelableExtra(Intent.EXTRA_INTENT); if (q != null) startActivity(q); } else if (e != 0) avisa("mal", 0, 0); return true; }

  static String tipo(String p) { String e = p.substring(p.lastIndexOf('.') + 1); switch (e) { case "html": return "text/html"; case "js": return "text/javascript"; case "json": return "application/json"; case "webp": return "image/webp"; case "png": return "image/png"; case "jpg": return "image/jpeg"; case "mp3": return "audio/mpeg"; case "mp4": return "video/mp4"; case "woff2": return "font/woff2"; default: return "application/octet-stream"; } }
  WebResourceResponse sirve(String ruta, Map<String, String> cab) {
    if (ruta == null || ruta.equals("/")) ruta = "/index.html"; Map<String, String> h = new HashMap<String, String>(); h.put("Access-Control-Allow-Origin", "*"); h.put("Cache-Control", "no-cache"); String t = tipo(ruta), enc = t.startsWith("text") || t.endsWith("json") ? "utf-8" : null;
    try {
      File nuevo = paq.archivo(ruta.substring(1)); InputStream in = nuevo != null ? new FileInputStream(nuevo) : getAssets().open("juego" + ruta, AssetManagerModo.ALEATORIO); String rango = null; if (cab != null) for (Map.Entry<String, String> e : cab.entrySet()) if ("range".equalsIgnoreCase(e.getKey())) rango = e.getValue();
      if (t.startsWith("audio") || t.startsWith("video")) { h.put("Accept-Ranges", "bytes"); int n = in.available();
        if (rango != null && rango.startsWith("bytes=")) { String[] q = rango.substring(6).split("-"); int a = q[0].isEmpty() ? 0 : Integer.parseInt(q[0].trim()), z = q.length > 1 && !q[1].trim().isEmpty() ? Math.min(n - 1, Integer.parseInt(q[1].trim())) : n - 1; if (a >= n) { in.close(); h.put("Content-Range", "bytes */" + n); return new WebResourceResponse(t, enc, 416, "Fuera de rango", h, new ByteArrayInputStream(new byte[0])); }
          long falta = a; while (falta > 0) { long s = in.skip(falta); if (s <= 0) break; falta -= s; } h.put("Content-Range", "bytes " + a + "-" + z + "/" + n); h.put("Content-Length", String.valueOf(z - a + 1)); return new WebResourceResponse(t, enc, 206, "Partial Content", h, new Tramo(in, z - a + 1)); }
        h.put("Content-Length", String.valueOf(n)); }
      return new WebResourceResponse(t, enc, 200, "OK", h, in);
    } catch (Exception e) { return new WebResourceResponse("text/plain", "utf-8", 404, "No existe", h, new ByteArrayInputStream(new byte[0])); }
  }
  static final class AssetManagerModo { static final int ALEATORIO = android.content.res.AssetManager.ACCESS_RANDOM; }
  static final class Tramo extends FilterInputStream { int q; Tramo(InputStream i, int n) { super(i); q = n; }
    @Override public int read() throws IOException { if (q <= 0) return -1; int r = in.read(); if (r >= 0) q--; return r; }
    @Override public int read(byte[] b, int o, int n) throws IOException { if (q <= 0) return -1; int r = in.read(b, o, Math.min(n, q)); if (r > 0) q -= r; return r; }
    @Override public int available() throws IOException { return Math.min(q, in.available()); } }

  /** Regreso del navegador después de entrar con Google o Facebook. El código solo sirve en el teléfono que lo pidió. */
  void regreso(Intent i) { Uri u = i == null ? null : i.getData(); if (u == null || web == null || !"ghetto507".equals(u.getScheme()) || !"vuelta".equals(u.getHost())) return; String c = u.getQueryParameter("code"); if (c == null || !c.matches("[\\w-]{8,200}")) c = ""; web.evaluateJavascript("window.vuelta&&vuelta('" + c + "')", null); }
  @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); if (!instalando(i)) regreso(i); }
  void completa() { getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION); }
  @Override public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); if (f) completa(); }
  @Override public void onRequestPermissionsResult(int c, String[] p, int[] r) { if (c == 7 && pidiendo != null) { if (r.length > 0 && r[0] == PackageManager.PERMISSION_GRANTED) pidiendo.grant(new String[]{PermissionRequest.RESOURCE_AUDIO_CAPTURE}); else pidiendo.deny(); pidiendo = null; } }
  @Override protected void onActivityResult(int c, int r, Intent d) { if (c == 8 && archivo != null) { archivo.onReceiveValue(r == RESULT_OK && d != null && d.getData() != null ? new Uri[]{d.getData()} : null); archivo = null; } completa(); }
  @Override public void onBackPressed() { if (web == null) { super.onBackPressed(); return; } web.evaluateJavascript("window.atras?window.atras():0", new ValueCallback<String>() { @Override public void onReceiveValue(String v) { if (!"1".equals(v)) moveTaskToBack(true); } }); }
  @Override protected void onPause() { super.onPause(); visible = false; if (web != null) { web.evaluateJavascript("window.fondo&&fondo(1)", null); web.onPause(); } }
  @Override protected void onResume() { super.onResume(); visible = true; if (!espera.isEmpty()) { final File f = new File(espera); espera = ""; new Thread(new Runnable() { @Override public void run() { try { if ((Boolean) PackageManager.class.getMethod("canRequestPackageInstalls").invoke(getPackageManager())) instala(f); else avisa("permiso", 0, 0); } catch (Exception e) { avisa("mal", 0, 0); } } }).start(); } if (web == null && falta) arma(); if (web != null) { web.onResume(); web.evaluateJavascript("window.fondo&&fondo(0)", null); completa(); } }
  @Override protected void onDestroy() { if (web != null) { web.destroy(); web = null; } super.onDestroy(); }
}
