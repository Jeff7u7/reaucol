# Plan

Objetivo: que el Tripper Dash se sienta hecho para la moto, sin perder Android Auto ni tapar una maniobra.

Punto de partida: REau 0.5.0 (`07ddd0a`). Referencia de ideas: el video de REAutoShare. Se toman ideas, no diseños.

## Fases

| Fase | Qué trae | Estado |
|---|---|---|
| 1 | Bienvenida, llamada entrante y lluvia en pantalla completa | Código listo. Falta compilar el APK y probar en la moto |
| 2 | Menú propio en el tablero en lugar del de Android Auto, con el joystick y desde el celular | Programado, falta probarlo en la moto |
| 3A | Pantalla de música y voz propia | Música y video con la moto detenida: programados, falta probarlos en la moto. Voz: pendiente |
| 3C | Control del tablero desde el celular: mapa, música, menú, canción, video y destino | Programado, falta probarlo en la moto |
| 3B | Velocímetro y panel de viaje | Por diseñar |
| 4 | Rodada en grupo y video del viaje | Sin compromiso: la primera necesita un servidor y compartir ubicación, la segunda es casi otra app |

## Fase 1
**Bienvenida:** saludo según la hora, si va a llover en la próxima hora y batería del celular. Una vez por proyección, 6 segundos.
**Llamada:** quién llama y qué lado del joystick contesta. Solo sin ruta activa. Al contestar vuelve el mapa y queda la tarjeta pequeña de REau.
**Lluvia:** en cuántos minutos empieza, qué tan fuerte y las próximas cuatro franjas de 15 minutos. 8 segundos, máximo una vez cada media hora, y con ruta solo si la próxima maniobra está a 1 km o más.
En Bogotá los minutos son un estimado (salen con `~`), porque Open-Meteo solo tiene datos reales por cuartos de hora en Norteamérica y Europa central.

Se apaga en Ajustes → **Pantallas completas de REau en el tablero**.

### Verificado en el computador
- 23 pruebas nuevas: reglas de aparición, vidrio, burbuja, tamaño de letra, contraste y lluvia.
- `detekt` 1.23.8 sin hallazgos nuevos en `app/src/main`.
- Comparación de errores de compilación de toda la app contra el original: nada nuevo salvo librerías de AndroidX que ese computador no tenía.

### Sin verificar todavía
- Compilación completa, lint y las pruebas del proyecto original (las corre GitHub Actions).
- Cualquier cosa en el celular o en la moto, incluido el firmware 13.10.

### Prueba en la moto (detenida, luego una vuelta corta)
1. Apaga la proyección en REau. Abre **REau Dev**, empareja el tablero y enciende.
2. Aparece la bienvenida unos 6 segundos y luego Android Auto.
3. Repite y toca el joystick: la bienvenida se va de inmediato.
4. Sin ruta, pide que te llamen: pantalla completa. Contesta con el joystick a la izquierda.
5. Con una ruta activa, que te llamen otra vez: el mapa **no** se tapa.
6. Mira si el video se congela o parpadea al entrar y salir cada pantalla. Es el riesgo principal.
7. Si algo falla: apaga el interruptor y sigue usando la app normal. Guarda el registro desde Ajustes.

### Música y video
1. En Ajustes, "En el tablero", elige la pantalla de la canción: carátula, texto o completa.
2. Cambia de canción. Debe verse 8 segundos.
3. Con la moto detenida y sin ruta, enciende "Video del celular en el tablero" y acepta la pregunta de Android.
4. Abre un video en pantalla completa con el celular acostado. Debe aparecer tras unos 5 segundos.
5. Mueve la moto. El video debe quitarse solo, en unos 2 segundos como máximo, y dejar la canción.

### Control desde el celular
Está en **Pantalla de Android Auto**, debajo de la imagen. Solo funciona si la proyección se inició con **Encender**; con **Enviar fondo** no hay Android Auto.
1. Con el tablero mostrando Android Auto, toca Abrir mapa, Abrir música, Menú de apps y Atrás.
2. Toca Mostrar la canción: debe quedarse hasta el siguiente toque, y quitarse sola cerca de una maniobra.
3. Escribe un destino y toca Google Maps; repite con Waze. Sin confirmar: que cada app pase la ruta al tablero. Si el tablero abre la otra app de mapas, hay que tocar la correcta en la imagen.

### Voz y música (ya viene en REau, falta probarlo)
REau pasa la voz del micrófono del casco a Gemini en Android Auto. No hay que programar nada para pedir música.
**Resultado de Jef (29/12): Gemini da error.** Falta ver el mensaje exacto en el registro.
1. Casco emparejado con el celular **antes** de encender la proyección. Permiso de micrófono concedido e interruptor "Gemini" activo.
2. En el tablero, modo multimedia, joystick **abajo**: se abre Gemini.
3. "Pon [canción] en YouTube Music", "Pon música de [artista] en YouTube Music" y la versión en aleatorio.
4. Anotar qué órdenes entiende y si YouTube Music pide Premium.

Descartado por ahora: palabra de activación propia por el micrófono del casco. Obliga a tener el micrófono Bluetooth siempre abierto, y en ese modo la música suena con calidad de llamada.

## Fase 2: menú propio
Después de la bienvenida queda el menú de REau, no el de Android Auto: Mapa, Música, Clima, Video y Más apps. Lados mueven, centro abre, arriba vuelve. Con ruta manda el mapa.

Visto en el video de Jef (01/01/2027): la imagen y el control desde el celular funcionan en el firmware 13.10. El tablero arranca en su modo mapa: con la burbuja oculta no pasa los lados, y "arriba" abre su propio "¿Salir de navegación?"; al confirmar se cae la proyección. Por eso el menú muestra la burbuja hasta el primer centro.

**Por probar:** que los lados muevan el menú desde el primer toque, que la burbuja se vaya con el centro y que "arriba" vuelva al menú después de eso.

## Fase 3 (borrador)
- **Música y voz:** ver `fork/diseno/musica.md` y `fork/adr/002-voz-y-video.md`.
- **Velocímetro y panel de viaje:** falta decidir la fuente. La velocidad del tablero ya se ve abajo, así que solo vale la pena si agrega algo (promedio, máxima, altura).

## Mantener el fork al día
`git remote add original https://github.com/Murkiriel/reau`, luego `git fetch original` y combinar en una rama aparte. Royal Enfield ya le pidió a otro proyecto (OpenDash) retirar el protocolo, así que conviene conservar esta copia.
