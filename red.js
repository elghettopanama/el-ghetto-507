// Red. Cada jugador publica su estado completo; la sala lo reparte. Dos transportes con la misma interfaz:
//  - la sala en vivo de la página publicada en Claude
//  - el servidor propio (servidor.js), cuando la página se abre desde ahí
const Red = {
  ok:false, tipo:null, id:'yo', sala:null, onLista:null, onCaida:null,

  // la página web pública del juego: mismo enlace directo que la app, así juegan juntos celular y PC
  web(){ return !window.PLOMO_WS && !window.claude && /^https?:$/.test(location.protocol); },
  async iniciar(){
    if (window.PLOMO_WS) return this.iniciarWS();
    if (window.GhettoApp || this.web()) return this.iniciarApp();
    if (!window.claude || !claude.use) return false;
    const r = await claude.use('room');
    if (!r) return false;
    this.r = r; this.tipo = 'claude';
    return new Promise(done => {
      const muerta = () => { this.ok = false; done(false); this.onCaida && this.onCaida(); };
      r.onConnection(c => { this.ok = c; done(c || this.ok); this.onLista && this.onLista(); }, muerta);
      r.onPeers(() => this.onLista && this.onLista(), () => {});
      setTimeout(() => done(this.ok), 15000);
    });
  },
  // En la app: si el servidor oficial está encendido se usa; si no, los teléfonos se conectan directo entre ellos
  async iniciarApp(){ let propio = ''; try { propio = localStorage.getItem('pyp-serv') || ''; } catch {} const d = this.servidor(); let hay = false; if (d && !window.PYP_PEER) { const c = new AbortController(), t = setTimeout(() => c.abort(), 4500); try { hay = (await fetch(this.casa()+'/api/estado', {signal:c.signal, credentials:'omit'})).ok; } catch {} clearTimeout(t); } if (hay || propio) { if (await this.iniciarWS(d)) return true; this.ws = null; if (propio) return false; }
    this.tipo = 'p2p'; try { this.ok = await Directo.inicia(); } catch { this.ok = false; } Directo.onVoz = (a, m) => this.onSenal && this.onSenal(a, m); Directo.onPierde = c => { this.sala = c; this.onCaida && this.onCaida(); }; if (this.ok) this.id = Directo.id; this.onLista && this.onLista(); return this.ok; },
  // salas abiertas a todos, una lista fija por modo: entra a la primera con cupo o abre la siguiente
  async abierta(md, rk, cabe=1){ let malas = 0; for (let k = 0; k < 8; k++) { const c = 'X'+'ABCDEFGH'[md]+(rk ? 'R' : 'N')+'ABCDEFGH'[k]; try { await Directo.entra(c, true); if (cabe > 1 && Object.keys(Directo.estados).length > 8-cabe) { Directo.sale(); malas = 0; continue; } this.id = Directo.id; this.sala = c; return c; } catch (e) { if (e.message !== 'llena' && ++malas > 2) throw e; } } throw new Error('llena'); },
  // dirección de tu servidor en la app: juego.midominio.com, o 192.168.0.10:8080 en la misma wifi
  FABRICA:'ghetto507.htspanama.net', servidor(){ let d = ''; try { d = localStorage.getItem('pyp-serv') || ''; } catch {} d = (d || this.FABRICA).trim().replace(/^(https?|wss?):\/\//i, '').replace(/\/.*$/, ''); if (!/^[a-z0-9.\-]+(:\d+)?$/i.test(d)) return ''; return (/^(\d+\.){3}\d+|^localhost/.test(d) ? 'ws://' : 'wss://')+d+'/ws'; },
  // dirección web del mismo servidor, para las cuentas
  casa(){ if (window.PLOMO_WS) return location.origin; if (!window.GhettoApp) return ''; const d = this.servidor(); return d.replace(/^ws/, 'http').replace(/\/ws$/, ''); },
  // si no hay red o el servidor está apagado, sigue intentando callado y entra solo cuando vuelva
  insiste(){ if (this.t_ || !(window.PLOMO_WS || window.GhettoApp) || this.ok) return; this.t_ = setTimeout(() => { this.t_ = 0; if (this.ok || document.hidden) return this.insiste(); this.iniciar().then(ok => { this.onLista && this.onLista(); if (!ok) this.insiste(); }, () => this.insiste()); }, 12000); },
  iniciarWS(dir){
    this.tipo = 'ws'; this.estados = {}; this.lista = [];
    return new Promise(done => {
      let ws; try { ws = this.ws = new WebSocket(dir || (location.protocol === 'https:' ? 'wss://' : 'ws://') + location.host + '/ws'); } catch { this.ok = false; return done(false); } setTimeout(() => done(this.ok), 9000);
      ws.onmessage = e => {
        const m = JSON.parse(e.data);
        if (m.t === 'hola') { this.id = m.id; this.ok = true; done(true); }
        if (m.t === 'salas') { this.lista = m.r; this.gente = m.g|0; this.onLista && this.onLista(); }
        if (m.t === 'entro') { this._entro && this._entro(m.ok); }
        if (m.t === 'voz') this.onSenal && this.onSenal(m.de, m.d);
        if (m.t === 'e') { const n = Date.now();
          for (const k in m.p) this.estados[k] = {d:m.p[k], at:n};
          for (const k of m.f || []) delete this.estados[k]; }
      };
      ws.onclose = () => { if (this.ws !== ws) return done(false); const iba = this.ok; this.ok = false; done(false); if (iba && this.onCaida) this.onCaida(); this.insiste(); }; ws.onerror = () => {};
    });
  },
  // Salas abiertas, según lo que anuncian sus anfitriones
  salas(){
    if (this.tipo === 'ws') return this.lista;
    if (!this.r) return [];
    const v = {};
    for (const p of this.r.peers()) { const s = p.presence.sala;
      if (s && typeof s === 'object' && !p.sameTab && /^[A-Z]{4}$/.test(s.c)) v[s.c] = {c:s.c, n:s.n|0, md:s.md|0, mp:s.mp|0}; }
    return Object.values(v);
  },
  async entrar(cod, crea){
    if (this.tipo === 'p2p') { await Directo.entra(cod, crea); this.id = Directo.id; this.sala = cod; return; }
    if (this.tipo === 'ws') {
      this.estados = {};
      const ok = await new Promise(r => { this._entro = r; this.ws.send(JSON.stringify({t:'entrar', c:cod})); setTimeout(() => r(false), 8000); });
      if (!ok) throw new Error('llena');
      this.sala = cod; return;
    }
    this.nr = await this.r.join('sala-' + cod.toLowerCase());
    for (let i = 0; i < 30 && !this.nr.peers().some(p => p.sameTab); i++) await new Promise(r => setTimeout(r, 100));
    const yo = this.nr.peers().find(p => p.sameTab) || this.r.peers().find(p => p.sameTab);
    if (!yo) { this.nr.leave(); throw new Error('conexión'); }
    this.id = yo.peer; this.sala = cod; try { this.nr.on('voz', m => { if (!m.sameTab && m.data && m.data.a === this.id) this.onSenal && this.onSenal(m.peer, m.data.d); }, () => {}); } catch {}
  },
  publicar(e){
    if (!this.sala) return; if (this.tipo === 'p2p') return Directo.publica(e);
    if (this.tipo === 'ws') { if (this.ws.readyState === 1) this.ws.send(JSON.stringify({t:'e', d:e})); }
    else this.nr.presence(e).catch(() => {});
  },
  // señal privada para armar la voz entre dos jugadores
  senal(a, d){ if (!this.sala) return; if (this.tipo === 'p2p') return Directo.voz(a, d); if (this.tipo === 'ws') this.ws.readyState === 1 && this.ws.send(JSON.stringify({t:'voz', a, d})); else this.nr.emit('voz', {a, d}).catch(() => {}); },
  anunciar(s){ if (this.tipo === 'claude') this.r.presence({sala:s}).catch(() => {}); },
  // -> [[id, estado, últimaVez]] sin contarme a mí
  otros(){
    if (!this.sala) return [];
    if (this.tipo === 'p2p') return Object.entries(Directo.estados).filter(([k]) => k !== this.id).map(([k, v]) => [k, v.d, v.at]);
    if (this.tipo === 'ws') return Object.entries(this.estados).filter(([k]) => k !== this.id).map(([k, v]) => [k, v.d, v.at]);
    return this.nr.peers().filter(p => !p.sameTab && p.kind === 'viewer' && p.presence.p).map(p => [p.peer, p.presence, p.updatedAt]);
  },
  salir(){
    if (!this.sala) return; if (this.tipo === 'p2p') { Directo.sale(); this.sala = null; return; }
    if (this.tipo === 'ws') { this.ws.readyState === 1 && this.ws.send(JSON.stringify({t:'salir'})); this.estados = {}; }
    else { this.anunciar(null); this.nr.leave().catch(() => {}); this.nr = null; }
    this.sala = null;
  },
};
