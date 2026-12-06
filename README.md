# Android Launcher

Launcher para Android 10 o posterior (API 29+) con Inicio en vertical, favoritas y colecciones sobre el fondo de pantalla del teléfono. Desde Inicio puedes abrir una app con un toque o deslizar hacia arriba para buscarla con el teclado.

## Instalar Launcher Dev desde main

**Launcher Dev** es la variante para probar el proyecto. Puede convivir con tu launcher habitual y con la versión de distribución. Cada paquete conserva sus propias favoritas, colecciones, historial, colores y autorización de notificaciones.

| Variante | Nombre en Android | Paquete | Firma |
| --- | --- | --- | --- |
| Debug | Launcher Dev | `com.renato.launcher.dev` | Clave debug local que genera la herramienta de compilación |
| Release | Launcher | `com.renato.launcher` | Clave de distribución del proyecto |

### 1. Compilar el APK

Esta ruta se ha probado en **Fedora 44 x86-64**. Instala Git, ADB, Java y Android CLI si aún los necesitas.

```sh
sudo dnf install git curl android-tools java-25-openjdk-headless
curl -fsSL https://dl.google.com/android/cli/latest/linux_x86_64/install.sh -o /tmp/android-cli-install.sh
bash /tmp/android-cli-install.sh
```

Clona el repositorio público e instala la plataforma y las herramientas del SDK.

```sh
git clone --branch main https://github.com/RenatoA2508/android-launcher.git
cd android-launcher
~/.local/bin/android sdk install platforms/android-37.0 build-tools/37.0.0 platform-tools
```

En un clon nuevo, indica la ruta del SDK. Si ya tienes un `local.properties`, comprueba que su entrada `sdk.dir` apunte a tu instalación. El siguiente comando usa la ubicación de Fedora.

```sh
printf 'sdk.dir=%s/Android/Sdk\n' "$HOME" > local.properties
./gradlew --console=plain :app:assembleDebug
```

El APK queda en `app/build/outputs/apk/debug/app-debug.apk`. El Wrapper usa Gradle 9.5.0 y selecciona JDK 17 para el daemon. En Fedora, Java 25 arranca el Wrapper. La primera compilación necesita conexión para descargar las herramientas y dependencias. El proyecto usa SDK 37 para compilar y como objetivo. Debug compila sin credenciales de release. Si ya tienes un SDK en otro sistema, configura su ruta y usa el Wrapper incluido (`gradlew.bat` en Windows). [Configuración de la app](app/build.gradle.kts) · [Criterio del JDK](gradle/gradle-daemon-jvm.properties)

También puedes abrir la raíz del proyecto en Android Studio, sincronizar Gradle, seleccionar la variante `debug` del módulo `app` y pulsar **Run** con un teléfono o emulador de API 29 o superior. Después de la instalación, elige Launcher Dev como Inicio igual que en el paso siguiente.

### 2. Instalar en el teléfono y elegir Inicio

Activa **Depuración USB** en las opciones para desarrolladores, conecta el teléfono desbloqueado y acepta la autorización de depuración. Sustituye el serial del ejemplo por el que ADB muestre con el estado `device`.

```sh
adb devices -l
serial='SERIAL_DEL_TELEFONO'
adb -s "$serial" install -r app/build/outputs/apk/debug/app-debug.apk
adb -s "$serial" shell am start -W -n com.renato.launcher.dev/com.renato.launcher.MainActivity
```

Pulsa **Set as default launcher** y elige **Launcher Dev**. Pulsa Inicio para empezar. Puedes volver a tu launcher anterior desde **Ajustes → Aplicaciones → Aplicaciones predeterminadas → Aplicación de inicio**. El nombre del menú depende del fabricante. Para actualizar Dev conservando tus datos, vuelve a compilar e instalar con `install -r` y la misma clave debug.

### 3. Activar las insignias (opcional)

En **Acceso a notificaciones** habilita **Launcher Dev** si quieres ver los contadores. Android concede ese acceso por aplicación, independientemente de cuál tenga el rol de Inicio. Estos comandos muestran quién tiene el rol y abren el ajuste de notificaciones.

```sh
adb -s "$serial" shell cmd role get-role-holders android.app.role.HOME
adb -s "$serial" shell am start -a android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS
```

## Usar el launcher

| Función | Cómo usarla |
| --- | --- |
| **Inicio y favoritas** | El reloj y la fecha aparecen sobre tu fondo. En Inicio vacío pulsa **Seleccionar aplicaciones**. Después, mantén pulsado un espacio libre y elige **Editar favoritas**. Selecciona hasta 14 apps y pulsa **Listo**. Mantén pulsada y arrastra una favorita para cambiar su posición en la cuadrícula de dos columnas. |
| **Colecciones** | En el editor de favoritas abre **Crear colecciones** o **Editar colecciones**. Pulsa **Nueva**, ponle nombre, añade las apps y confirma con **Listo**. Puedes tener hasta seis colecciones y ordenar sus tarjetas e integrantes. Toca una tarjeta para ver sus apps. Una app puede estar a la vez en una colección y en Favoritas. |
| **Acciones de una app** | Toca el icono para abrirla en su perfil. Con una pulsación larga puedes consultar su información, quitarla de Inicio o de una colección cuando corresponda, o solicitar su desinstalación a Android. |
| **Búsqueda** | Un swipe corto y rápido hacia arriba abre Búsqueda con el teclado. Si arrastras despacio, el panel sigue al dedo, se detiene cuando haces una pausa y retrocede contigo. Al soltar antes de la mitad vuelve a Inicio. Desde la mitad completa la apertura y muestra el teclado. Las esquinas se aplanan al alcanzar el borde. |
| **Buscar una app** | Escribe su nombre, parte de una palabra, sus siglas o un alias conocido como `wsp` para WhatsApp. Toca el resultado o confirma con el teclado para abrir el primero. |
| **Historial** | Con el campo vacío, **Recientes** muestra aperturas desde el launcher y **Buscadas recientemente** muestra apps abiertas desde una consulta escrita. Cada sección reúne hasta cuatro apps, sin repetirlas entre ambas. Si buscas una app que ya está en las cuatro recientes, se actualiza allí. |
| **Todas las aplicaciones** | Desde Búsqueda con el campo vacío, abre el catálogo alfabético. Desplázate por la cuadrícula de cuatro columnas o usa el índice lateral para saltar a una inicial. |
| **Insignias** | Un icono muestra el total de avisos activos aptos para insignia de su paquete y perfil. La tarjeta de colección suma los de sus miembros. Si se descarta el último aviso válido, desaparece el indicador. Los valores por encima de 99 se muestran como **99+**. |

### Apariencia y colores

Mantén pulsado un espacio vacío de Inicio y elige **Apariencia → Colores**. **Seguir los colores del sistema** es la opción inicial. En **Personalizar**, elige **Acento** para botones, selecciones y foco del buscador, o **Paneles** para el tinte compartido por Búsqueda y Colecciones. Mueve la barra de tono o escribe un HEX de seis dígitos, con `#` opcional.

La opacidad va de **Más fondo** (0 %) a **Más opaco** (100 %). La barra de búsqueda y la colección de muestra permiten ver el borrador sobre tu propio fondo. El tinte se extiende detrás del encabezado, los controles y las acciones de Ajustes. Búsqueda lo usa desde el principio del arrastre. El texto adapta su contraste y los iconos de las apps conservan sus colores originales.

**Guardar** conserva la elección tras reabrir el launcher. **Cancelar** y Atrás descartan el borrador. **Restablecer colores del sistema** prepara el cambio al modo del sistema y se confirma con **Guardar**.

## Comprobar la instalación

1. Añade una app a Favoritas y a una colección. Abre la app desde Inicio y comprueba que aparece en **Recientes**. Busca otra por nombre, ábrela desde el resultado y revisa **Buscadas recientemente**.
2. Haz un swipe rápido. Vuelve a Inicio y repite con un arrastre lento, una pausa y un retroceso. Comprueba tanto la cancelación por debajo de la mitad como la apertura completa con teclado.
3. En Colores, mueve la opacidad de un panel claro y luego de uno oscuro. Cancela un cambio, guarda otro y vuelve a abrir el launcher para comparar. Observa el mismo detalle del fondo en Ajustes y Búsqueda.
4. Con un aviso válido de la app del primer paso, comprueba el número en la favorita y la colección. Descarta el último aviso de esa colección y comprueba que ambos indicadores desaparecen.

Para ejecutar las pruebas automatizadas, usa el Wrapper desde la raíz. Las pruebas unitarias se ejecutan en el ordenador. Las instrumentadas comprueban el paquete Dev y la actualización de la insignia de colección en el dispositivo elegido.

```sh
./gradlew --console=plain :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest
adb -s "$serial" install -r app/build/outputs/apk/debug/app-debug.apk
adb -s "$serial" install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s "$serial" shell am instrument -w com.renato.launcher.dev.test/androidx.test.runner.AndroidJUnitRunner
```

## Documentación

- [Producto](docs/PRODUCT.md) describe las funciones y los datos que conserva cada instalación.
- [Uso y pruebas en el teléfono](docs/UX.md) detalla los gestos, los colores y el diagnóstico de insignias.
- [Arquitectura](docs/ARCHITECTURE.md) relaciona la interfaz, el almacenamiento y el servicio de notificaciones con su código.
- [Historial y pruebas pendientes](docs/ROADMAP.md) recoge las entregas incorporadas en `main` y la cobertura prevista.
