# El Ghetto 507

Juego PvP 3D ambientado en barrios de Panamá, para navegador y Android. Desarrollado por **Kraven AI Technology**.

Versión actual: 3.7.0

## Qué hay aquí

- `juego/`: el juego completo y su servidor. Cómo instalarlo está en [juego/LEEME.md](juego/LEEME.md).
- `android/`: el proyecto del APK. Se compila con `JUEGO=../juego bash compila.sh`.

## Lo que no está incluido

- **La canción del lobby** (`juego/son/cancion.mp3`). Sin ella suena la música original del juego.
- **La llave de firma del APK** (`llave.jks` y `llave.properties`). Para compilar tu propia versión, pon la tuya en `android/`.
- **La configuración del servidor.** Copia `juego/config.ejemplo.json` como `juego/config.json` y complétala.

## Créditos

Los personajes, texturas y sonidos de terceros conservan su propia licencia: [CREDITOS.md](juego/CREDITOS.md), [CREDITOS-SONIDO.md](juego/CREDITOS-SONIDO.md) y [LICENCIA-ROCKETBOX.md](juego/LICENCIA-ROCKETBOX.md).
