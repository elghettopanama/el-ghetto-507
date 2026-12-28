// Voz de la radio: cada quien le manda su audio directo a los compañeros de equipo, solo mientras mantiene el botón.
const Voz = {on:false, mic:null, sal:{}, ent:{}, equipo:() => [], nota:() => {}, son:() => {}, ac:() => null, vol:1, no:false,
  ICE:{iceServers:[{urls:'stun:stun.l.google.com:19302'}]},
  async habla(v, corto){
    if (!v) { if (this.on && !corto) this.son('radioB'); this.on = false; this.quiere = false; if (this.mic) this.mic.getAudioTracks().forEach(t => t.enabled = false); return; }
    this.on = true; this.quiere = true; this.son('radioA');
    if (!this.equipo().length) return; // sin compañeros humanos no hace falta el micrófono
    if (!this.mic) { if (this.no || !navigator.mediaDevices || !window.RTCPeerConnection) return this.falla();
      try { this.mic = await navigator.mediaDevices.getUserMedia({audio:{echoCancellation:true, noiseSuppression:true, autoGainControl:true}}); this.mic.getAudioTracks().forEach(t => t.enabled = false); } catch { this.no = true; return this.falla(); } }
    if (!this.quiere) return; this.mic.getAudioTracks().forEach(t => t.enabled = true); for (const id of this.equipo()) this.llama(id);
  },
  falla(){ this.nota('Sin micrófono aquí. Usa las órdenes de radio', 'mal'); },
  async junta(pc){ if (pc.iceGatheringState !== 'complete') await new Promise(r => { const t = setTimeout(r, 1500); pc.onicegatheringstatechange = () => { if (pc.iceGatheringState === 'complete') { clearTimeout(t); r(); } }; }); return pc.localDescription.sdp.split('\r\n').filter(l => !/^a=(extmap|rtcp-fb|ssrc)/.test(l) || /cname/.test(l)).join('\r\n'); },
  async llama(id){ const v = this.sal[id]; if (v && !/failed|closed|disconnected/.test(v.connectionState)) return; try { const pc = this.sal[id] = new RTCPeerConnection(this.ICE), t = pc.addTransceiver(this.mic.getAudioTracks()[0], {direction:'sendonly', streams:[this.mic]}); const C = RTCRtpSender.getCapabilities && RTCRtpSender.getCapabilities('audio'); if (C && t.setCodecPreferences) t.setCodecPreferences(C.codecs.filter(c => /opus/i.test(c.mimeType))); await pc.setLocalDescription(await pc.createOffer()); Red.senal(id, {k:'o', s:await this.junta(pc)}); } catch { delete this.sal[id]; } },
  async oye(id, d){ if (!d || typeof d.s !== 'string' || d.s.length > 6000 || !window.RTCPeerConnection || !this.equipo().includes(id)) return;
    try { if (d.k === 'a') { const pc = this.sal[id]; if (pc && pc.signalingState === 'have-local-offer') await pc.setRemoteDescription({type:'answer', sdp:d.s}); return; }
      if (d.k !== 'o') return; this.ent[id] && this.ent[id].close(); const pc = this.ent[id] = new RTCPeerConnection(this.ICE); pc.ontrack = e => this.suena(e.streams[0] || new MediaStream([e.track])); await pc.setRemoteDescription({type:'offer', sdp:d.s}); await pc.setLocalDescription(await pc.createAnswer()); Red.senal(id, {k:'a', s:await this.junta(pc)}); } catch {} },
  // suena como radio: sin graves ni agudos
  suena(st){ const el = new Audio(); el.srcObject = st; el.muted = true; el.play().catch(() => {}); const a = this.ac(); if (!a) return; const s = a.createMediaStreamSource(st), h = a.createBiquadFilter(), l = a.createBiquadFilter(), g = this.g ||= a.createGain(); h.type = 'highpass'; h.frequency.value = 420; l.type = 'lowpass'; l.frequency.value = 3300; g.gain.value = this.vol*1.6; s.connect(h).connect(l).connect(g); g.connect(a.destination); this.el = el; },
  ponVol(v){ this.vol = v; if (this.g) this.g.gain.value = v*1.6; },
  cuelga(){ for (const l of [this.sal, this.ent]) for (const k in l) { try { l[k].close(); } catch {} delete l[k]; } if (this.mic) { this.mic.getTracks().forEach(t => t.stop()); this.mic = null; } this.on = false; }};
