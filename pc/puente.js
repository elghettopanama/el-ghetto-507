// Lo único que el juego puede pedirle al programa de PC: su versión, abrir un enlace en el navegador y cerrarse.
const {contextBridge, ipcRenderer} = require('electron'), v = (process.argv.find(a => a.startsWith('--ghetto-version=')) || '').split('=')[1] || '';
contextBridge.exposeInMainWorld('GhettoApp', {version:() => v, pc:() => true, tienda:() => false, abrir:u => ipcRenderer.send('abrir', String(u)), salir:() => ipcRenderer.send('salir'), actualiza:v => ipcRenderer.send('actualiza', String(v)), cancela:() => ipcRenderer.send('cancela'), listo:() => ipcRenderer.send('listo'), estrena:() => ipcRenderer.send('estrena'), alAvanzar:f => ipcRenderer.on('avance', (e, p, a, b) => f(p, a, b))});
// solo en la prueba automática, que corre en una máquina sin tarjeta gráfica
if (process.argv.includes('--ghetto-liviano')) try { localStorage.setItem('pyp-cal', 'baja'); } catch {}
