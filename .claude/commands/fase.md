---
description: Lleva una función por diseño, arquitectura y desarrollo hasta el APK
argument-hint: <función o número de fase de fork/PLAN.md>
---
Trabaja en: $ARGUMENTS

1. Lee `fork/PLAN.md` y ubica la fase. Crea la rama `colombia/<nombre>` desde la última rama de fase.
2. Agente `disenador`: propuesta y SVG. **Muéstrale las imágenes a Jef y espera su visto bueno.**
3. Agente `arquitecto`: ADR, archivos y pruebas.
4. Agente `desarrollador`: código, pruebas y `./gradlew :app:testDebugUnitTest :app:detekt :app:lintDebug :app:assembleDebug`.
5. Con el S26 conectado, instala el APK y revisa el registro mientras Jef prueba **con la moto detenida**.
6. Actualiza `fork/PLAN.md` con lo probado y lo pendiente. Sube la rama solo cuando Jef lo pida; al subirla, GitHub Actions publica el APK.
