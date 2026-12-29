# Skills revisadas

Revisión del 29/12/2026: licencia, actividad, contenido y scripts de cada repo. Se copiaron solo las que aportan a este proyecto, fijadas a un commit. Para actualizarlas, se revisa el cambio antes de copiar.

## Adoptadas
| Skill | Rol | Origen | Commit | Licencia |
|---|---|---|---|---|
| `frontend-design` | Diseñador | anthropics/skills | `719bc4d` | Apache-2.0 |
| `documentation-and-adrs` | Arquitecto | GuillemRoca/agent-skills-android | `68fd141` | MIT |
| `kotlin-concurrency-and-flow` | Arquitecto, desarrollador | chrisbanes/skills | `fda56de` | Apache-2.0 |
| `android-device-testing` | Desarrollador | GuillemRoca/agent-skills-android | `68fd141` | MIT |
| `systematic-debugging` | Desarrollador | obra/superpowers | `522986d` | MIT |
| `verification-before-completion` | Desarrollador | obra/superpowers | `522986d` | MIT |
| `pantalla-tripper` | Los tres | propia | | AGPL-3.0 |

De `systematic-debugging` se quitaron un script de shell y un ejemplo en TypeScript que aquí no sirven, y se ajustó el párrafo que los usaba.

## Descartadas por ahora
| Repo | Por qué |
|---|---|
| android/skills (Google) | Es bueno y oficial, pero trata temas que esta fase no toca. `android-cli` instala con `curl \| bash`. Vuelve a mirarse `bitmap-memory-analyzer` y `android-profiler` si hay problemas de memoria o ritmo |
| skydoves/compose-performance-skills, aldefy/compose-skill, anhvt52/jetpack-compose-skills | Son de Compose. Las pantallas del tablero se dibujan en Canvas, no en Compose |
| new-silvermoon/awesome-android-agent-skills | Arquitectura Android genérica (Retrofit, ViewModel, Coil) que REau no usa |
| `to-plan` y `orchestrate` de chrisbanes | Atadas a su propio sistema de seguimiento |
| Listas "awesome" y paquetes de más de 100 agentes | Demasiado genéricos: cargan contexto sin aportar al tablero |
