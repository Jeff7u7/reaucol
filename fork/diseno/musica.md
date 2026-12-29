# Música y voz: propuesta para aprobar

**Pregunta que responde:** ¿qué está sonando? Se lee en medio segundo.

## Tres estilos
| Estilo | Principal | Para quién |
|---|---|---|
| A. Carátula | carátula de 124 px, canción y artista | reconocer el álbum |
| B. Solo texto | canción a 44 px y progreso en el borde del vidrio | el más limpio y el más liviano para el tablero |
| C. Toda la zona | la carátula llena el tablero, oscurecida un 62 % para leer encima | el más vistoso y el más pesado |

## Qué se personaliza
- **Estilo:** A, B o C.
- **Color de acento:** vino, dorado, azul o tomado de la carátula.
- **Cuándo aparece:** 8 segundos al cambiar de canción, fija si no hay ruta, o nunca.
- **Barra de progreso:** sí o no.

Con ruta activa manda la regla de siempre: solo 8 segundos y con la próxima maniobra a 1 km o más.

## Estados
Nombre muy largo: se achica y luego se corta. Sin artista: se omite. Sin carátula: placa lisa. Sin duración: sin barra.

## De dónde salen los datos
Android Auto ya entrega canción, artista, carátula, duración y segundo actual (`playback.proto`). No hay permisos nuevos. La barra se actualiza cada 5 segundos, no en cada cuadro.
