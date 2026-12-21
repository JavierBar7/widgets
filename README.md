# Liquid Glass Widgets para Android

Colección de **6 widgets nativos y responsive** para Android (`AppWidgetProvider` + `RemoteViews` con renderizado de superficies **Liquid Glass** en alta densidad) y una app compañera en **Jetpack Compose** para personalizar el cristal en tiempo real.

## Widgets incluidos

1. **Panel Todo en Uno (`DashboardWidgetProvider`) — Responsive**
   - Combina en una sola tarjeta adaptable: Reloj, Clima, Batería de audífonos, Próximos eventos y Reproductor Spotify con ícono centrado.
   - Cambia automáticamente entre vista compacta y vista expandida completa al redimensionar en el escritorio.
2. **Reproductor Spotify (`MediaWidgetProvider` + `MediaNotificationListener`) — Responsive**
   - **Ícono / carátula de la canción centrado** con halo luminoso Liquid Glass.
   - Controles de reproducción (`Anterior`, `Play/Pausa`, `Siguiente`, `-15s`, `+15s`), barra de progreso y accesos directos de Spotify (`Me gusta`, `Aleatorio`, `Repetir`, `Buscar`, `Tu Biblioteca`, `Abrir Spotify`).
3. **Reloj (`ClockWidgetProvider`)**
   - Hora en vivo (`TextClock` 12h/24h), fecha y próxima alarma del sistema (`AlarmManager.nextAlarmClock`), escalando tipografía según el tamaño.
4. **Clima (`WeatherWidgetProvider`)**
   - Temperatura actual, condición meteorológica, máxima/mínima, humedad y viento usando **Open-Meteo** (sin API key) y `WorkManager`.
5. **Calendario (`CalendarWidgetProvider`)**
   - Cápsula Liquid Glass con el día actual + 1, 2 o 3 próximos eventos de `CalendarContract.Instances` según la altura del widget.
6. **Batería de Audífonos (`HeadphonesBatteryWidgetProvider` + `BluetoothBatteryReceiver`)**
   - Anillo de progreso **Liquid Glass** adaptable con porcentaje en vivo para audífonos Bluetooth, detección por cable/USB-C y modo demo.

## Personalización Liquid Glass

Desde la app principal (`MainActivity`) puedes elegir:
- **4 acabados de color**: Cristal Puro, Obsidiana, Aurora Cyan, Rosa Ámbar.
- **3 diseños de refracción**: Cápsulas Flotantes, Bento Prismático, Centrado Minimal.
- **Opacidad**, **brillo especular** y **curvatura de bordes**.

## Cómo compilar

```bash
./gradlew assembleDebug
```
