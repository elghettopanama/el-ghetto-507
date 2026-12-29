// El Ghetto 507 para PC. Abre el juego que viene dentro del programa, en su propia ventana.
const {app, BrowserWindow, protocol, shell, session, ipcMain, Menu, net} = require('electron'), fs = require('fs'), path = require('path');
const RAIZ = app.isPackaged ? path.join(process.resourcesPath, 'juego') : path.join(__dirname, '..', process.env.JUEGO_DIR || 'juego'), INICIO = 'ghetto://juego/index.html', PRUEBA = process.argv.includes('--prueba');
const TIPOS = {'.html':'text/html; charset=utf-8', '.js':'text/javascript; charset=utf-8', '.json':'application/json', '.jpg':'image/jpeg', '.png':'image/png', '.webp':'image/webp', '.mp3':'audio/mpeg', '.mp4':'video/mp4', '.woff2':'font/woff2'};
let win = null, pend = ''; const Paquete = require('./paquete.js'); let paq = null;
protocol.registerSchemesAsPrivileged([{scheme:'ghetto', privileges:{standard:true, secure:true, supportFetchAPI:true, corsEnabled:true, stream:true}}]);
app.commandLine.appendSwitch('force_high_performance_gpu'); app.commandLine.appendSwitch('disable-features', 'CalculateNativeWinOcclusion'); app.commandLine.appendSwitch('autoplay-policy', 'no-user-gesture-required');

async function sirve(q){
  const u = new URL(q.url); let r; try { r = decodeURIComponent(u.pathname); } catch { return new Response('', {status:400}); } if (r === '/') r = '/index.html';
  const f = path.normalize(path.join(RAIZ, r)); if (u.host !== 'juego' || !f.startsWith(RAIZ+path.sep) || !TIPOS[path.extname(f)]) return new Response('No existe', {status:404});
  let b; try { b = await fs.promises.readFile(paq ? paq.archivo(path.relative(RAIZ, f).split(path.sep).join('/')) : f); } catch { return new Response('No existe', {status:404}); }
  const h = {'content-type':TIPOS[path.extname(f)], 'cache-control':'no-cache', 'accept-ranges':'bytes'}, g = /^bytes=(\d+)-(\d*)$/.exec(q.headers.get('range') || '');
  if (g && +g[1] < b.length) { const a = +g[1], z = g[2] ? Math.min(+g[2], b.length-1) : b.length-1; return new Response(b.subarray(a, z+1), {status:206, headers:{...h, 'content-range':`bytes ${a}-${z}/${b.length}`}}); }
  return new Response(b, {headers:h});
}
const afuera = u => { if (/^https?:\/\//.test(String(u))) shell.openExternal(String(u)); };
// Regreso del navegador después de entrar con Google. El código solo sirve en la PC que lo pidió.
function regreso(args){ const u = (args || []).find(a => /^ghetto507:\/\/vuelta/.test(a)); if (!u) return; const c = /[?&]code=([\w-]{8,200})(?:&|$)/.exec(u); pend = c ? c[1] : ''; if (win && !win.webContents.isLoading()) entrega(); }
function entrega(){ if (!pend || !win) return; const c = pend; pend = ''; win.webContents.executeJavaScript(`window.vuelta&&vuelta('${c}')`).catch(() => {}); }

function abre(){
  win = new BrowserWindow({width:1280, height:720, minWidth:960, minHeight:540, backgroundColor:'#0c0f12', show:false, title:'El Ghetto 507', icon:path.join(__dirname, 'icono.png'), autoHideMenuBar:true,
    webPreferences:{preload:path.join(__dirname, 'puente.js'), contextIsolation:true, sandbox:true, nodeIntegration:false, backgroundThrottling:false, additionalArguments:['--ghetto-version='+(paq ? paq.version : app.getVersion()), ...(PRUEBA ? ['--ghetto-liviano'] : [])]}});
  win.once('ready-to-show', () => { if (!PRUEBA) win.setFullScreen(true); win.show(); });
  win.webContents.on('did-finish-load', () => setTimeout(entrega, 1500));
  win.webContents.setWindowOpenHandler(({url}) => { afuera(url); return {action:'deny'}; });
  win.webContents.on('will-navigate', (e, u) => { if (!u.startsWith('ghetto://juego/')) { e.preventDefault(); afuera(u); } });
  // F11 o Alt+Enter: pantalla completa o ventana. Se bloquean los atajos de navegador que cerrarían la partida (Ctrl+W, Ctrl+R) y el zoom.
  win.webContents.on('before-input-event', (e, k) => { if (k.type !== 'keyDown') return; const t = k.key.toLowerCase(); if (t === 'f11' || k.alt && t === 'enter') { win.setFullScreen(!win.isFullScreen()); e.preventDefault(); } else if (k.control && ['+', '-', '=', '0'].includes(t)) e.preventDefault(); });
  win.on('page-title-updated', e => e.preventDefault()); { const yo = win; win.on('closed', () => { if (win === yo) win = null; }); }
  win.loadURL(INICIO); if (PRUEBA) prueba();
}
// Prueba automática al armar el instalador: abre el juego, revisa que cargó y sale. Escribe prueba.json y, si puede, una foto.
function prueba(){ const malos = [], t0 = Date.now(), aca = f => path.join(process.cwd(), f), tope = (p, ms, q) => Promise.race([p, new Promise((_, no) => setTimeout(() => no(new Error('tardó: '+q)), ms))]); let ok = false;
  const anota = o => fs.writeFileSync(aca('prueba.json'), JSON.stringify({ok, ...o, malos, seg:Math.round((Date.now()-t0)/1000)}, null, 1)); anota({paso:'abre'});
  win.webContents.on('console-message', d => { if (d.level === 'error') malos.push(d.message); }); win.webContents.on('did-fail-load', (e, c, d) => malos.push(c+' '+d)); win.webContents.on('render-process-gone', (e, d) => malos.push('se cayó: '+d.reason)); app.on('child-process-gone', (e, d) => malos.push(d.type+': '+d.reason));
  setTimeout(async () => { let o = {}; try { o = await tope(win.webContents.executeJavaScript(`({v:window.GhettoApp&&GhettoApp.version(), juego:typeof Nueva, menu:!!document.getElementById('menu'), gl:!!document.createElement('canvas').getContext('webgl2'), guarda:(localStorage.setItem('x_','1'),localStorage.getItem('x_')), seguro:isSecureContext})`), 300000, 'página'); ok = o.v === app.getVersion() && o.juego === 'object' && o.menu && o.gl && o.guarda === '1'; } catch (e) { malos.push(String(e)); }
    anota(o); try { fs.writeFileSync(aca('prueba.png'), (await tope(win.webContents.capturePage(), 20000, 'foto')).toPNG()); } catch (e) { malos.push(String(e)); anota(o); }
    process.exit(ok ? 0 : 1); }, 45000); }

if (!PRUEBA && !app.requestSingleInstanceLock()) app.quit(); else {
  app.on('second-instance', (e, a) => { if (win) { if (win.isMinimized()) win.restore(); win.focus(); } regreso(a); });
  if (app.isPackaged && !PRUEBA) app.setAsDefaultProtocolClient('ghetto507');
  if (!PRUEBA) { paq = new Paquete(path.join(app.getPath('userData'), 'paquete'), RAIZ, app.getVersion(), {pide:(u, o) => net.fetch(u, o)}); paq.abre(); }
  ipcMain.on('salir', () => app.quit()); ipcMain.on('actualiza', (e, v) => paq && paq.actualiza(String(v), (p, a, b) => win && win.webContents.send('avance', p, a, b))); ipcMain.on('cancela', () => { if (paq) paq.para = true; }); ipcMain.on('listo', () => paq && paq.listo()); ipcMain.on('estrena', () => { if (!paq || paq.va) return; paq.abre(); const v = win; abre(); v && v.destroy(); }); ipcMain.on('abrir', (e, u) => afuera(u));
  app.whenReady().then(() => { Menu.setApplicationMenu(null); app.setAppUserModelId('net.kravenai.ghetto507'); protocol.handle('ghetto', sirve);
    const deja = new Set(['pointerLock', 'fullscreen', 'clipboard-sanitized-write']), s = session.defaultSession;
    s.setPermissionRequestHandler((w, p, r, d) => r(deja.has(p) || p === 'media' && !(d.mediaTypes || []).includes('video')));
    regreso(process.argv); abre(); });
  app.on('window-all-closed', () => app.quit());
}
