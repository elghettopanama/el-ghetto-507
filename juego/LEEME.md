# El Ghetto 507™: servidor propio

© 2026 Kraven AI Technology. Todos los derechos reservados.

## Jugar en línea

**La app no necesita este servidor para jugar en línea.** Los teléfonos se conectan directo entre ellos. Solo usan el servicio gratuito de PeerJS (`0.peerjs.com`) para encontrarse, y su repetidor cuando la red del celular no permite la conexión directa. Quien abre la sala reparte la partida; si se va, otro toma el puesto.

Este servidor sirve para dos cosas: tener partidas más estables cuando haya mucha gente, y entrar con Google, Facebook o correo. Si está encendido en `https://ghetto507.htspanama.net`, la app lo usa sola.

En las partidas directas los jugadores de una misma sala pueden llegar a ver la dirección IP de los demás, como en cualquier juego de este tipo.

### Encender el servidor propio (opcional)

1. En el DNS de htspanama.net crea un registro **A**: nombre `ghetto507`, valor la IP pública de tu VPS.
2. En el panel del VPS deja abiertos los puertos TCP 80 y 443.
3. Copia esta carpeta al VPS y, en PowerShell **como administrador**, dentro de ella:

       powershell -ExecutionPolicy Bypass -File .\instalar-windows.ps1 -Dominio ghetto507.htspanama.net

   Instala lo necesario, pone el certificado HTTPS y deja el juego encendido aunque el VPS se reinicie.
   En Linux: `sudo bash instalar-linux.sh ghetto507.htspanama.net`.
4. Abre https://ghetto507.htspanama.net en el celular. Si carga el juego, la app también entra en línea.

Si quieres otro dominio, cámbialo en `Red.FABRICA` (`red.js`) y en `direccion` (`config.json`), y vuelve a compilar el APK.

Para probar en tu PC sin instalar nada: `npm install` y `node servidor.js`, y abre http://localhost:8080.

## Entrar con Google, Facebook y correo

Los botones ya funcionan; falta que pongas tus claves en `config.json` y reinicies el servidor (tarea `ElGhetto507-Juego`). Nunca subas `config.json` a GitHub.

- **Google**: console.cloud.google.com > APIs y servicios > Credenciales > Crear ID de cliente OAuth > Aplicación web. URI de redirección: `https://ghetto507.htspanama.net/vuelta/google`. Copia el ID y el secreto en `google`.
- **Facebook**: developers.facebook.com > Crear app > Facebook Login > Web. URI de redirección: `https://ghetto507.htspanama.net/vuelta/facebook`. Política de privacidad: `https://ghetto507.htspanama.net/privacidad`. Copia el ID y el secreto en `facebook` y pasa la app a modo publicado.
- **Correo**: los datos SMTP de una cuenta tuya, por ejemplo `juego@htspanama.net`, en `correo`. Manda un código de 6 números; no hay contraseñas.

Las cuentas se guardan en `datos/cuentas.json`. Haz copia de esa carpeta. No tiene los datos de Google ni Facebook, solo un identificador, el nombre y el progreso.

## Archivos

- `datos.js`: armas, estilos de juego, ciudades, barrios, modos y opciones del creador de personaje. Ahí se ajusta el balance.
- `juego.js`: reglas, bots, controles, sonido y marcador.
- `mundo.js`: todo el 3D (barrios, personajes, luz, cámara).
- `cosas.js` y `cosas.json`: armas y autos detallados, y la placa de Panamá.
- `armas.js`: accesorios y pinturas de las armas. Precios y efectos del taller están en `datos.js`.
- `modelos.json`, `tex/`, `son/`: personajes, texturas y sonidos. Ver `CREDITOS.md`.
- `sonidos.js`: índice de las grabaciones de `son/pack0.mp3` y `son/pack1.mp3`. Créditos en `CREDITOS-SONIDO.md`.
- `mapa3d.js`: el mapa de Panamá del menú. `cuentas.js`: cuentas con Google, Facebook y correo.
- `directo.js`: partidas de teléfono a teléfono, sin servidor.
- `red.js`: conexión entre jugadores. `voz.js`: la voz de la radio.
- `mando.js`: botones del celular que se mueven y teclas de PC. `telas.js` y `cabezas.js`: máscaras de tela.
- Cajas: premios y probabilidades en `CAJAS`, en `juego.js`; ediciones de armas en `EDIC` y piezas en `TALLER`, en `datos.js`.
- `accesorios.js`: caretas, lentes, dijes, relojes y bolsos. Precios en `TIENDA` y `BANDA`, en `datos.js`.
- `servidor.js`: entrega el juego y reparte el estado de las salas (máximo 8 por sala).

Límite conocido: cada jugador lleva la cuenta de su propia vida, así que alguien que modifique el código puede hacer trampa.
El rango de la clasificatoria se guarda en el equipo de cada jugador: es personal, no una tabla compartida.
Para una versión pública con ranking o dinero hay que mover esa decisión al servidor.

## Canción e intro
`son/cancion.mp3` es la canción del lobby y `tex/kraven.mp4` el logo animado que sale al abrir. Para cambiarlos, reemplaza el archivo con el mismo nombre. Antes de abrir el juego al público, consigue el permiso de los dueños de la canción.

## App de Android
El APK trae el juego completo adentro y juega en línea solo. Si no hay internet, juega contra bots y sigue intentando. Para probar con otro servidor: Ajustes > Servidor propio (avanzado); en la misma wifi sirve la IP y el puerto, por ejemplo `192.168.0.10:8080`.
Si minimizas la app, la partida queda guardada. Si el teléfono la cierra por falta de memoria, al abrirla antes de 30 minutos sigue donde iba.

## Radio con voz
La voz va directo entre compañeros de equipo. El navegador solo da el micrófono con HTTPS (o en localhost): ponle un certificado al dominio. En algunas redes de celular la voz directa no conecta; para esos casos hace falta un servidor TURN y agregarlo en `Voz.ICE`, en `voz.js`.
