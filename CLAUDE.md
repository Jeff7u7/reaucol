# REau Colombia

Fork personal de [REau](https://github.com/Murkiriel/reau) (AGPL-3.0) para el Tripper Dash de una Royal Enfield Guerrilla 450. Lleva Android Auto al tablero y le suma pantallas propias.
Habla en español, corto y directo. El código, los KDoc y los nombres van en inglés, como en el proyecto original.

## Lo que no se negocia
1. **El mapa va primero.** Nada tapa una maniobra cercana. Las reglas viven en `scene/SceneDirector.kt` y cada una tiene prueba.
2. **Solo el lado del celular.** Nunca proponer cambios al firmware del tablero: hay garantía.
3. **La franja de abajo no es nuestra.** El celular solo dibuja 526×300; velocidad, marcha, gasolina y testigos los pinta el tablero.
4. **Ideas sí, copias no.** Nada de iconos, textos ni diseños de REAutoShare, de la app oficial ni de otras apps (ver `CONTRIBUTING.md`).
5. **Sin datos privados en el repo:** ni nombre del Wi-Fi del tablero, ni ubicaciones, ni contactos, ni registros de viaje.

## Cómo se trabaja
`/fase <qué>` recorre los tres roles: `disenador` → `arquitecto` → `desarrollador`. Cada uno entrega algo verificable antes de pasar al siguiente. El plan está en `fork/PLAN.md`.

## Comandos
- Probar: `./gradlew :app:testDebugUnitTest`
- Analizar: `./gradlew :app:detekt :app:lintDebug`
- APK de prueba: `./gradlew :app:assembleDebug` (queda como "REau Dev", al lado de REau)
- Instalar: `adb install -r app/build/outputs/apk/debug/app-debug.apk`
- Registro en vivo: `adb logcat --pid=$(adb shell pidof -s com.reau.app.dev)`
- Ver un diseño sin moto: correr `SceneArtTest` y abrir `app/build/scenes/*.svg`

## Trampas conocidas
- Un aviso del compilador rompe la compilación, y lint también.
- Todo texto visible va en los 10 idiomas (`values*/strings.xml`).
- Hay pruebas que leen el código fuente (`*IsWiredTest`): si cambias una línea que vigilan, entiende por qué antes de tocar la prueba.
- Un ajuste nuevo se registra en `REauSettings`, `SettingsStore`, `SettingsInUse`, `LiveTuning` y `SettingsScreen`.
- REau y REau Dev no pueden proyectar a la vez: apaga una antes de encender la otra.
