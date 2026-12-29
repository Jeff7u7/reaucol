# ADR 002: voz propia y video de YouTube Music

**Estado:** 29/12/2026. El video con la moto detenida está aceptado por Jef y programado. La voz sigue propuesta.

## Voz propia: viable, con una duda por resolver
Gemini le da error a Jef. Camino propuesto, sin Gemini:
1. Joystick abajo en modo multimedia. Aparece "Te escucho".
2. REau graba con el micrófono del casco (`PhoneVoice`, que ya existe) y le pasa ese audio al reconocedor de voz de Android (Android 13 o superior).
3. Se separa la orden: canción o artista, y si es en aleatorio.
4. Se le pide a la sesión de YouTube Music que busque y reproduzca.

**Costo:** permiso de acceso a notificaciones, que es como Android deja controlar a otro reproductor. Es un permiso amplio: se usaría solo para eso.
**Duda:** no está confirmado que YouTube Music acepte órdenes de búsqueda de otra app, ni con cuenta gratuita ni con Premium. Se prueba con un botón de prueba antes de construir el resto. Si no las acepta, el plan B es Spotify o volver a Gemini.
**Antes de nada:** el error de Gemini puede ser el micrófono sin permiso, y eso rompería también la voz propia. Se revisa en el registro.

## Video: solo con la moto detenida
Android Auto entrega la carátula, no el video. Por eso solo se ve la carátula. Para mostrar video hay que capturar la pantalla del celular, con el permiso de captura y la pantalla encendida.

- **En movimiento, no se hace.** Ni como opción oculta. Quita la vista de la vía, y en Colombia una pantalla con video para quien conduce puede terminar en multa.
- **Detenida, se puede,** a 6 cuadros por segundo como máximo: se ve a saltos. El límite es del tablero; a 12 dejó de responder a los botones.
- **Cómo saber que está detenida:** velocidad del GPS en cero durante 5 segundos. Al moverse o perder la señal vuelve la carátula. El tablero no le dice a REau si está en neutro o con el gato puesto.

## Orden propuesto
Pantalla de música, prueba de la orden a YouTube Music, voz propia y, al final, video detenido.
