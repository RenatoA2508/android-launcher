# Estado del proyecto

## Integrado en main

La etiqueta `v1.0.0-rc1` apunta a `55b7aea`. Los cambios posteriores de RC2 entraron en `bca6543`. El APK compilado desde main declara `1.0.0-rc1` con código 1. Para identificar una instalación de desarrollo comprueba también el paquete y la revisión compilada.

| Etapa | Entrega integrada |
| --- | --- |
| Inicio y descubrimiento | Rol HOME, apps instaladas y distribución de Inicio. [PR 1](https://github.com/RenatoA2508/android-launcher/pull/1), [PR 2](https://github.com/RenatoA2508/android-launcher/pull/2), [PR 3](https://github.com/RenatoA2508/android-launcher/pull/3) |
| Búsqueda e interacción | Campo con teclado, historial, ranking compartido y acciones de Inicio. [PR 4](https://github.com/RenatoA2508/android-launcher/pull/4), [PR 5](https://github.com/RenatoA2508/android-launcher/pull/5), [PR 6](https://github.com/RenatoA2508/android-launcher/pull/6) |
| Insignias, colecciones y catálogo | Conteo de avisos por perfil, agrupación ordenada y Todas las aplicaciones. [PR 7](https://github.com/RenatoA2508/android-launcher/pull/7), [PR 8](https://github.com/RenatoA2508/android-launcher/pull/8), [PR 9](https://github.com/RenatoA2508/android-launcher/pull/9) |
| RC1 y cambios posteriores | Persistencia y ciclo de vida, limpieza al desinstalar, 14 favoritas y 6 colecciones, separación de historiales y catálogo visual compartido. [PR 10](https://github.com/RenatoA2508/android-launcher/pull/10), [PR 11](https://github.com/RenatoA2508/android-launcher/pull/11) |
| Launcher Dev, gesto y apariencia | Entorno Fedora, variante de desarrollo independiente, Búsqueda que sigue al dedo, colores persistentes y ajustes translúcidos. El total de insignias de colección se actualiza en pantalla. [Preparación en PR 12](https://github.com/RenatoA2508/android-launcher/pull/12) · [Integración en PR 13](https://github.com/RenatoA2508/android-launcher/pull/13) |

La revisión `5d91c22` corrige el total de colección y añade la prueba Compose. La revisión `5c52dcb` extiende el fondo translúcido de Búsqueda al menú de Inicio y a toda la pantalla Colores. [Diagnóstico de insignias](UX.md#incidencia-de-insignias-en-launcher-dev) · [Pruebas de apariencia](UX.md#apariencia--colores)

## Cobertura pendiente

Queda repetir la prueba de contadores con una misma app en los perfiles personal y de trabajo y con otros fabricantes. La [arquitectura](ARCHITECTURE.md#del-aviso-al-número) describe la identidad por paquete y perfil que se debe comprobar.
