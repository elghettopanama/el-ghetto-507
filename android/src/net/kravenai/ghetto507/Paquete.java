package net.kravenai.ghetto507;

import java.io.*;
import java.net.*;
import java.nio.charset.Charset;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/**
 * Actualización dentro de la app. El juego son archivos sueltos: cada versión trae una lista firmada con la huella de cada uno.
 * Se bajan solo los que cambiaron, se revisa la huella y se cambia de versión de un golpe. Si la nueva no abre, se vuelve a la anterior.
 */
class Paquete {
  static final String REPO = "https://github.com/elghettopanama/el-ghetto-507/releases/download/v", CRUDO = "https://raw.githubusercontent.com/elghettopanama/el-ghetto-507/",
    PUBLICA = "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAvaYTp9C8qLaCZqv8Sr0wbZVgDsCsQFvyW12fCLzVK/dtgL+y0ctTYpLUjZ2f8nRZ+mcCb2Vu/EZO4vqYvEIMEnJVt+AgtytfoAN2OmZD7NmRN9XdHCGygQd14F+huIYdFm6gcphlCdF/hwn6JdJLIBKsxmgZTJzYhdzI7D5qD5uvZnIoDKDa4H9HegJA151++faKn4jxI0O65RRDLWdZVofxCDJ8gi4iYRluhtuNYjOOzc4DutRXo03+7JYnJe2r3teTa9r5qrHJByl4aQd+ud3mok+v3YhGjEy6xIXFXEd9VvoVXNLkqKyG31BJtBFwJRkOOrryxj86FoMqjhJKTwIDAQAB";
  static final Charset U8 = Charset.forName("UTF-8");
  interface Aviso { void va(long hecho, long total); }
  static final class Lista { String version = "0.0.0", base = "", apk = ""; int nativo = 99; long pesoApk; final Map<String, String> huella = new HashMap<String, String>(); final Map<String, Long> peso = new HashMap<String, Long>(); }

  final File dir, obj; final Lista fija; Lista act; final int nativo; String repo = REPO, crudo = CRUDO, publica = PUBLICA; volatile boolean para;
  Paquete(File dir, String listaFija, int nativo) { this.dir = dir; this.nativo = nativo; obj = new File(dir, "obj"); obj.mkdirs(); Lista f; try { f = lee(listaFija); } catch (Exception e) { f = new Lista(); } fija = f; act = f; }

  static Lista lee(String t) throws IOException { Lista l = new Lista(); String[] q = t.split("\n"); if (q.length < 3 || !q[0].trim().equals("ghetto507 1")) throw new IOException("lista");
    for (String s : q) { String[] p = s.trim().split(" "); if (p[0].equals("version") && p[1].matches("\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}")) l.version = p[1]; else if (p[0].equals("nativo")) l.nativo = Integer.parseInt(p[1]); else if (p[0].equals("base")) l.base = p[1]; else if (p[0].equals("apk")) { l.apk = p[1]; l.pesoApk = Long.parseLong(p[2]); }
      else if (p[0].equals("f")) { if (p.length != 4 || !p[1].matches("[0-9a-f]{64}") || !p[3].matches("[A-Za-z0-9_][A-Za-z0-9_./@-]*") || p[3].contains("..")) throw new IOException("lista"); l.huella.put(p[3], p[1]); l.peso.put(p[3], Long.parseLong(p[2])); } }
    if (l.version.equals("0.0.0") || !l.huella.containsKey("index.html")) throw new IOException("lista"); return l; }
  static boolean mayor(String a, String b) { String[] x = a.split("\\."), y = b.split("\\."); for (int i = 0; i < 3; i++) { int p = Integer.parseInt(x[i]), q = Integer.parseInt(y[i]); if (p != q) return p > q; } return false; }
  static byte[] base64(String s) { int n = 0, v = 0; ByteArrayOutputStream o = new ByteArrayOutputStream(); for (int i = 0; i < s.length(); i++) { int c = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/".indexOf(s.charAt(i)); if (c < 0) continue; v = v << 6 | c; n += 6; if (n >= 8) { n -= 8; o.write(v >> n & 255); } } return o.toByteArray(); }
  boolean firmada(byte[] t, byte[] f) { try { Signature s = Signature.getInstance("SHA256withRSA"); s.initVerify(KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(base64(publica)))); s.update(t); return s.verify(base64(new String(f, U8))); } catch (Exception e) { return false; } }

  /** Al abrir la app: usa la versión bajada si es más nueva que la que trae el APK, está completa y no ha fallado al abrir. */
  void abre(int intentos) { act = fija; File a = new File(dir, "activa.txt"); if (!a.exists()) return; try { byte[] t = todo(new FileInputStream(a)); Lista l = lee(new String(t, U8));
      if (intentos >= 3 || !mayor(l.version, fija.version) || l.nativo > nativo || !firmada(t, todo(new FileInputStream(new File(dir, "activa.firma")))) || !completa(l)) { a.delete(); if (!mayor(l.version, fija.version)) limpia(fija); return; } act = l; } catch (Exception e) { a.delete(); } }
  boolean traida(String ruta, Lista l) { return l.huella.get(ruta).equals(fija.huella.get(ruta)); }
  boolean completa(Lista l) { for (String r : l.huella.keySet()) if (!traida(r, l) && new File(obj, l.huella.get(r)).length() != l.peso.get(r)) return false; return true; }
  /** Archivo bajado que reemplaza al del APK, o null si sirve el del APK. */
  File archivo(String ruta) { if (act == fija) return null; if (!act.huella.containsKey(ruta) || traida(ruta, act)) return null; return new File(obj, act.huella.get(ruta)); }

  static byte[] todo(InputStream i) throws IOException { try { ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[16384]; int n; while ((n = i.read(b)) > 0) { o.write(b, 0, n); if (o.size() > 4000000) throw new IOException("grande"); } return o.toByteArray(); } finally { i.close(); } }
  static HttpURLConnection red(String u) throws IOException { HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection(); c.setConnectTimeout(15000); c.setReadTimeout(25000); c.setUseCaches(false); if (c.getResponseCode() != 200) { c.disconnect(); throw new IOException("respuesta " + c.getResponseCode()); } return c; }
  static String hexa(byte[] b) { StringBuilder s = new StringBuilder(); for (byte x : b) s.append(String.format("%02x", x)); return s.toString(); }
  /** Baja a un archivo temporal, revisa tamaño y huella, y solo entonces le pone su nombre. */
  void baja(String u, File f, String huella, long peso, AtomicLong suma, Aviso av, long total) throws Exception { Exception mal = null; for (int v = 0; v < 4; v++) { if (para) throw new IOException("cancelada"); long antes = suma.get(), mio = 0; File t = new File(f.getPath() + ".tmp"); try { HttpURLConnection c = red(u); InputStream i = c.getInputStream(); OutputStream o = new BufferedOutputStream(new FileOutputStream(t)); MessageDigest m = MessageDigest.getInstance("SHA-256"); try { byte[] b = new byte[32768]; int n; while ((n = i.read(b)) > 0) { if (para) throw new IOException("cancelada"); mio += n; if (mio > peso) throw new IOException("tamaño"); m.update(b, 0, n); o.write(b, 0, n); av.va(suma.addAndGet(n), total); } } finally { o.close(); i.close(); c.disconnect(); }
        if (mio != peso || !hexa(m.digest()).equals(huella)) throw new IOException("archivo dañado"); f.delete(); if (!t.renameTo(f)) throw new IOException("guardar"); return; } catch (Exception e) { mal = e; suma.addAndGet(-mio); t.delete(); if (para) throw e; Thread.sleep(700L * (v + 1)); } } throw mal; }
  byte[] lista, firma;
  /** Trae la lista firmada de esa versión. */
  Lista busca(String v) throws Exception { if (!v.matches("\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}")) throw new IOException("versión"); lista = todo(red(repo + v + "/juego.txt").getInputStream()); firma = todo(red(repo + v + "/juego.txt.firma").getInputStream()); if (!firmada(lista, firma)) throw new IOException("firma"); Lista l = lee(new String(lista, U8)); if (!l.version.equals(v) || !l.base.startsWith(crudo)) throw new IOException("lista"); return l; }
  long falta(Lista l) { long n = 0; Set<String> ya = new HashSet<String>(); for (String r : l.huella.keySet()) { String h = l.huella.get(r); if (!traida(r, l) && ya.add(h) && new File(obj, h).length() != l.peso.get(r)) n += l.peso.get(r); } return n; }
  /** Baja lo que falta, de a cuatro archivos, y deja la versión lista para abrir. */
  void trae(final Lista l, final Aviso av) throws Exception { final long total = falta(l); final AtomicLong suma = new AtomicLong(); if (dir.getUsableSpace() > 0 && dir.getUsableSpace() < total + 20000000L) throw new IOException("espacio"); ExecutorService ex = Executors.newFixedThreadPool(4); List<Future<Object>> fs = new ArrayList<Future<Object>>(); Set<String> ya = new HashSet<String>(); av.va(0, total);
    for (final String r : l.huella.keySet()) { final String h = l.huella.get(r); final long p = l.peso.get(r); final File f = new File(obj, h); if (traida(r, l) || !ya.add(h) || f.length() == p && p > 0) continue; fs.add(ex.submit(new Callable<Object>() { @Override public Object call() throws Exception { baja(l.base + r, f, h, p, suma, av, total); return null; } })); }
    try { for (Future<Object> q : fs) q.get(); } catch (ExecutionException e) { para = true; ex.shutdownNow(); throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e; } finally { ex.shutdown(); ex.awaitTermination(20, TimeUnit.SECONDS); para = false; }
    if (!completa(l)) throw new IOException("incompleta"); pon("activa.firma", firma); pon("activa.txt", lista); }
  void pon(String n, byte[] b) throws IOException { File t = new File(dir, n + ".tmp"), f = new File(dir, n); FileOutputStream o = new FileOutputStream(t); try { o.write(b); o.getFD().sync(); } finally { o.close(); } if (!t.renameTo(f)) { f.delete(); if (!t.renameTo(f)) throw new IOException("guardar"); } }
  /** Borra lo bajado que ya no usa la versión abierta. */
  void limpia(Lista l) { Set<String> s = new HashSet<String>(l.huella.values()); File[] q = obj.listFiles(); if (q != null) for (File f : q) if (!s.contains(f.getName())) f.delete(); }
}
