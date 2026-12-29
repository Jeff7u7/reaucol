# ADR 001: pantallas propias sobre el video de Android Auto

**Estado:** aceptado, 29/12/2026

## Contexto
REau copia Android Auto en el tablero y le pone encima tarjetas pequeñas. Jef quiere pantallas grandes, hechas para el vidrio redondo. El tablero acepta un solo video de 526×300, lo decodifica por software y se ha congelado con cambios bruscos de tamaño o de ritmo.

## Decisión
Una pantalla propia (`Scene`) es una imagen quieta que el compositor pone sobre el cuadro completo, en el mismo flujo de video. Al quitarla, Android Auto sigue debajo como si nada: su sesión nunca se toca.

- `scene/` decide y describe el dibujo como datos, sin Android. Así las reglas y el diseño se prueban en segundos y sin moto.
- `video/SceneInk` pinta esa descripción una sola vez por cambio, no en cada cuadro.
- Un único interruptor, encendido de fábrica, apaga todo.

## Alternativas descartadas
- **Reemplazar Android Auto por una app con mapa propio:** semanas de trabajo para tener peor mapa que Google Maps.
- **Un segundo flujo de video para las pantallas:** cambiar de flujo es justo lo que congela el tablero.
- **Dibujarlas en Compose:** obliga a montar una ventana virtual para cuadros quietos.

## Consecuencias
- El cambio de mapa a pantalla genera un cuadro grande. Los fondos planos lo mantienen liviano, pero **hay que medirlo en la moto**.
- `LiveSides`, `DashCompositor` y `CompositorGl` son archivos del proyecto original: cada actualización puede traer conflictos ahí. Por eso el cambio en ellos es mínimo.
