# Get Some Head

App de Android para el grupo de amigos: cada día te da una palabra para completar **"cabeza de…"**.

## Qué hace (versión 0.1)

- **Palabra del día**: sale al azar de la librería que tengas elegida. Cambia a medianoche (hora de Madrid).
  No se repite ninguna hasta que hayan salido todas las de esa librería. Si cambias de librería a mitad
  de día, la palabra de hoy se queda igual; la nueva librería se usa a partir de mañana.
- **Librerías**: la General (14.034 sustantivos de uso actual) y las que crees tú. Solo puede haber una activa.
- Funciona **sin cuenta**: todo se guarda en el móvil.

- **Widget** de pantalla de inicio con la hoja de calendario.
- **Cuenta de Google opcional** (botón en Librerías) para guardar tus librerías en la nube.
- **Compartir librerías**: enlace (WhatsApp, email…), código QR o código corto de 6 caracteres.

## Firebase (login y compartir)

La app usa Firebase. Sin el archivo `app/google-services.json` compila igual, pero sin login ni compartir.

1. Proyecto en console.firebase.google.com con una app Android `com.ajaimestv.getsomehead`
   y la huella SHA-1 de `app/debug.keystore`.
2. Copiar `google-services.json` a `app/`.
3. Authentication: activar los proveedores **Google** y **Anónimo** (el anónimo se usa al compartir sin cuenta).
4. Firestore Database: crearla y pegar en Reglas el contenido de `firestore.rules`.

Los enlaces de compartir apuntan a una página gratuita en GitHub Pages (`docs/l/index.html`).

## Cómo probarla en el móvil

Cada versión nueva se publica en [Releases](https://github.com/AJaimeSTV/GetSomeHead/releases/latest):
descarga el `.apk` desde el móvil y ábrelo (Android pedirá permiso para instalar apps de fuera de Play Store).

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
- Frecuencias de uso (tiers, percentil y veces por millón): [wordfreq](https://github.com/rspeer/wordfreq),
  datos CC BY-SA 4.0 (`frecuencias.tsv`). Tiers con los cortes y colores de Warcraft Logs: Común, Poco común, Rara, Épica, Mítico, Legendario y «CR7 EL BICHO».
- Definiciones: [Wikcionario](https://es.wiktionary.org) en español, CC BY-SA 4.0, pedidas al pulsar «?».
- Tipografías Anton e Inter: SIL Open Font License 1.1 (`licencias/`).
