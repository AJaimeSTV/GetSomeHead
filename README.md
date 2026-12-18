# Get Some Head

App de Android para el grupo de amigos: cada día te da una palabra para completar **"cabeza de…"**.

## Qué hace (versión 0.1)

- **Palabra del día**: sale al azar de la librería que tengas elegida. Cambia a medianoche (hora de Madrid).
  No se repite ninguna hasta que hayan salido todas las de esa librería. Si cambias de librería a mitad
  de día, la palabra de hoy se queda igual; la nueva librería se usa a partir de mañana.
- **Librerías**: la General (14.034 sustantivos de uso actual) y las que crees tú. Solo puede haber una activa.
- Funciona **sin cuenta**: todo se guarda en el móvil.

Próximos pasos: login opcional con Google, compartir librerías con un enlace y el widget de pantalla de inicio.

## Cómo probarla en el móvil

Cada vez que se sube código a GitHub, se compila la app automáticamente. En la pestaña **Actions** del
repositorio, abre la última ejecución y descarga **GetSomeHead-apk**. Descomprime el zip, pasa el `.apk`
al móvil y ábrelo (Android pedirá permiso para instalar apps de fuera de Play Store).

## Para desarrollar

- Lenguaje: Kotlin. Pantallas: Jetpack Compose. Proyecto de Android Studio normal.
- `./gradlew testDebugUnitTest` ejecuta las pruebas y pinta las pantallas en
  `app/build/outputs/roborazzi/` (añade `-Proborazzi.test.record=true` para guardar las imágenes).
- `./gradlew assembleDebug` crea el APK en `app/build/outputs/apk/debug/`.

Estructura del código (`app/src/main/java/com/ajaimestv/getsomehead/`):

- `data/WordOfTheDay.kt`: las reglas de la palabra del día.
- `data/LibraryRepository.kt`: guarda librerías y estado en el móvil.
- `ui/components/CalendarCard.kt`: la hoja de calendario (se reutilizará en el widget).
- `ui/screens/`: pantalla principal, Librerías y crear/editar librería.

## Créditos y licencias

- Librería General: diccionario español de [FreeLing](https://github.com/TALP-UPC/FreeLing), del proyecto
  Spanish Resource Grammar del IULA (Universitat Pompeu Fabra), licencia LGPLLR. La lista filtrada se
  distribuye con la misma licencia (`app/src/main/assets/librerias/`).
- Tipografías Anton e Inter: SIL Open Font License 1.1 (`licencias/`).
