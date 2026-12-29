// Servidor propio de El Ghetto 507: entrega el juego y reparte el estado de cada sala.
// Uso: npm install && node servidor.js   (puerto con PORT=8080)
const http = require('http'), fs = require('fs'), path = require('path'), {WebSocketServer} = require('ws'), Cuentas = require('./cuentas.js');
const PORT = process.env.PORT || 8080, TIPOS = {'.html':'text/html; charset=utf-8', '.js':'text/javascript; charset=utf-8', '.json':'application/json', '.jpg':'image/jpeg', '.png':'image/png', '.mp3':'audio/mpeg', '.woff2':'font/woff2', '.webp':'image/webp', '.mp4':'video/mp4'};
const PUBLICOS = new Set(['/index.html','/datos.js','/sonidos.js','/red.js','/grupo.js','/directo.js','/nube.js','/social.js','/novedad.js','/peer.min.js','/voz.js','/juego.js','/mundo.js','/mapa3d.js','/armas.js','/extras.js','/cosas.js','/accesorios.js','/telas.js','/tatuajes.js','/mando.js','/cabezas.js','/cosas.json','/three.module.min.js','/modelos.json']); for (const d of ['tex','son','fue']) for (const f of fs.readdirSync(path.join(__dirname, d))) PUBLICOS.add('/'+d+'/'+f);
const web = http.createServer(async (q, r) => {
  if (await Cuentas.atiende(q, r, () => wss.clients.size)) return;
  let u = q.url.split('?')[0]; if (u === '/') u = '/index.html';
  if (!PUBLICOS.has(u)) { r.writeHead(404); return r.end('No existe'); }
  let b = fs.readFileSync(path.join(__dirname, u));
  if (u === '/index.html') b = String(b).replace('<script src="datos.js">', '<script>window.PLOMO_WS=1</script><script src="datos.js">');
  r.writeHead(200, {'content-type':TIPOS[path.extname(u)], 'cache-control':'no-cache'}); r.end(b);
});
const salas = new Map(); let sig = 1; // código -> Map(id -> {ws, d, nuevo})
const wss = new WebSocketServer({server:web, path:'/ws', maxPayload:8192});
const manda = (ws, o) => ws.readyState === 1 && ws.bufferedAmount < 262144 && ws.send(typeof o === 'string' ? o : JSON.stringify(o));
function sacar(c){ const s = salas.get(c.sala); if (!s) return; s.delete(c.id); for (const o of s.values()) manda(o.ws, {t:'e', p:{}, f:[c.id]}); if (!s.size) salas.delete(c.sala); c.sala = null; }
wss.on('connection', ws => {
  const c = {id:'j'+(sig++).toString(36)+Math.random().toString(36).slice(2, 6), sala:null, n:0}; ws.vivo = true; manda(ws, {t:'hola', id:c.id});
  ws.on('pong', () => ws.vivo = true); ws.on('error', () => {}); ws.on('close', () => sacar(c));
  ws.on('message', raw => {
    if (++c.n > 60) return; let m; try { m = JSON.parse(raw); } catch { return; } if (!m || typeof m !== 'object') return;
    if (m.t === 'entrar' && /^[A-Z]{4}$/.test(m.c)) { sacar(c); let s = salas.get(m.c); if (!s) salas.set(m.c, s = new Map()); if (s.size >= 8) return manda(ws, {t:'entro', ok:false});
      const p = {}; for (const [k, o] of s) if (o.d) p[k] = o.d; s.set(c.id, {ws, d:null}); c.sala = m.c; manda(ws, {t:'e', p}); manda(ws, {t:'entro', ok:true}); }
    if (m.t === 'voz' && c.sala && typeof m.a === 'string' && m.d && typeof m.d === 'object') { const o = salas.get(c.sala).get(m.a); if (o) manda(o.ws, {t:'voz', de:c.id, d:m.d}); }
    if (m.t === 'salir') sacar(c);
    if (m.t === 'e' && c.sala && m.d && typeof m.d === 'object') { const s = salas.get(c.sala); s.get(c.id).d = m.d; const x = JSON.stringify({t:'e', p:{[c.id]:m.d}}); for (const [k, o] of s) if (k !== c.id) manda(o.ws, x); }
  });
  ws.reset = () => c.n = 0; ws.enSala = () => c.sala;
});
setInterval(() => { const r = []; for (const [c, s] of salas) for (const o of s.values()) if (o.d && o.d.h && o.d.m) { r.push({c, n:s.size, md:o.d.m.md|0, mp:o.d.m.mp|0, k:o.d.m.rk ? 1 : 0}); break; } const x = JSON.stringify({t:'salas', r:r.slice(0, 20), g:wss.clients.size}); for (const w of wss.clients) { w.reset(); if (!w.enSala()) manda(w, x); } }, 1000);
setInterval(() => { for (const w of wss.clients) { if (!w.vivo) { w.terminate(); continue; } w.vivo = false; w.ping(); } }, 20000);
web.listen(PORT, () => console.log('El Ghetto 507 en http://localhost:'+PORT));
