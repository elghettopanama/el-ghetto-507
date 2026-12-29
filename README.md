# El Ghetto 507

Juego PvP 3D ambientado en barrios de Panamá, para navegador, Android y Windows. Desarrollado por **Kraven AI Technology**.

Versión actual: 3.15.0

**Jugar en el navegador:** https://elghettopanama.github.io/el-ghetto-507/

**Bajar el juego (Android y Windows):** https://github.com/elghettopanama/el-ghetto-507/releases/latest

## Qué hay aquí

- `juego/`: el juego completo y su servidor. Cómo instalarlo está en [juego/LEEME.md](juego/LEEME.md).
- `juego/nube.sql`: la tabla y las reglas de seguridad para guardar el progreso en Supabase.
- `android/`: el proyecto del APK. Se compila con `JUEGO=../juego bash compila.sh`.

## Lo que no está incluido

- **La llave de firma del APK** (`llave.jks` y `llave.properties`). Para compilar tu propia versión, pon la tuya en `android/`.
- **La configuración del servidor.** Copia `juego/config.ejemplo.json` como `juego/config.json` y complétala.

## Créditos

Los personajes, texturas y sonidos de terceros conservan su propia licencia: [CREDITOS.md](juego/CREDITOS.md), [CREDITOS-SONIDO.md](juego/CREDITOS-SONIDO.md) y [LICENCIA-ROCKETBOX.md](juego/LICENCIA-ROCKETBOX.md).

## Amigos y chat

`juego/social.js` es la pantalla de amigos y el chat. Sus tablas se crean en Supabase con `juego/nube.sql` y luego `juego/amigos.sql`.
