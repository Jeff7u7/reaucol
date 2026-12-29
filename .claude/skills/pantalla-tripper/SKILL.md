---
name: pantalla-tripper
description: Medidas, límites y receta para crear o cambiar una pantalla propia (Scene) en el Tripper Dash. Úsala al diseñar o programar cualquier cosa que se dibuje sobre el video del tablero.
---
# Pantallas del Tripper Dash

## El lienzo
| Qué | Valor |
|---|---|
| Cuadro | 526×300 px (`DashGlass`); el video es 528×304 |
| Vidrio | círculo de radio 263 centrado en (263, 263): corta las dos esquinas de arriba |
| Burbuja de maniobras del tablero | círculo de radio 68 en (79, 228), encima del video (`DashMask`). Puede salir sola en una llamada |
| Aviso "esperando Android Auto" | centrado abajo; deja libre desde y = 262 |
| Ritmo | 2 a 6 cuadros por segundo, 200 a 400 kbps |

Con ese ritmo no hay animación fluida. Diseña cuadros quietos: colores planos, formas grandes, sin degradados, sin sombras, sin ondas en movimiento.

## Legibilidad
- Dato principal de 34 px o más. Nada por debajo de 18 px.
- Contraste mínimo 7:1 en textos.
- Un dato principal y hasta dos secundarios. Si no cabe, sobra algo.
- El color nunca es la única señal: acompáñalo con forma o palabra.
- Cada acción se dibuja del lado del joystick que la ejecuta.

## Paleta (`SceneArt`)
`NIGHT` fondo · `BONE` texto · `ASH` secundario · `WINE` identidad · `GO` / `STOP` contestar y rechazar · `RAIN` lluvia.

## Cuándo puede aparecer
- Con ruta activa, solo si la próxima maniobra está a 1 km o más. Las llamadas nunca tapan una ruta.
- Toda pantalla termina sola y se quita con cualquier toque del joystick.
- Con el interruptor apagado o sin datos, no aparece. No se inventan datos.

## Receta
1. Agrega el caso a `Scene.kt` (solo datos ya redactados).
2. Regla y tiempos en `SceneDirector.kt`, con prueba en `SceneDirectorTest`.
3. Dibujo en `SceneArt.kt` como lista de `Mark`; súmalo a `scenes` en `SceneArtTest`, con un texto muy largo y un dato faltante.
4. Mira `app/build/scenes/*.svg`.
5. Datos y textos en `service/SceneFeed.kt`; cadenas en los 10 idiomas.
