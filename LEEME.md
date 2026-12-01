# Repostaje — app Android

Haces una foto al ticket de la gasolinera, la app lee fecha, hora, combustible, precio por litro, litros e importe, y la app abre el formulario «Control de Tickets de Repostaje» ya relleno. Allí adjuntas la foto y pulsas Enviar.

## Cómo funciona

La app lee el ticket **en el propio móvil** con el reconocimiento de texto de Google (ML Kit): no necesita Claude, ni cuentas, ni claves, y la lectura no gasta datos ni cuesta nada. Solo hace falta internet para enviar el formulario.

La lectura es automática pero no infalible (tickets arrugados, borrosos o con formatos raros). Por eso todos los datos se pueden revisar y corregir antes de abrir el formulario. La app busca la combinación precio × litros = importe para comprobar que los números cuadran.

## Cómo conseguir el .apk

### Opción A: GitHub, sin instalar nada

1. Crea un repositorio en GitHub (puede ser privado) y sube esta carpeta tal cual, incluida la carpeta oculta `.github`.
2. Ve a la pestaña **Actions**. La compilación «Compilar APK» arranca sola y tarda unos 5 minutos.
3. Cuando salga en verde, entra en ella y descarga **Repostaje-apk** al final de la página. Dentro del .zip está el `.apk`.

### Opción B: Android Studio

1. Instala Android Studio (gratis) y elige **Open** sobre esta carpeta.
2. Espera a que termine de sincronizar (la primera vez descarga cosas).
3. Menú **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.
4. El archivo queda en `app/build/outputs/apk/`.

## Instalarlo en el móvil

1. Pasa el `.apk` al móvil (por ejemplo por correo, Drive o cable).
2. Ábrelo. Android pedirá permitir **instalar apps de origen desconocido** para esa app (Archivos, Chrome…); acéptalo.
3. Te queda el icono **Repostaje** en el móvil.

## Uso

- **Datos fijos** (matrícula, conductor, DNI, departamento, provincia): se rellenan una vez y se recuerdan.
- **Foto**: «Toca para hacer o elegir una foto» → cámara o galería → «Leer datos del ticket».
- Revisa la tira de ticket, añade el **kilometraje** y pulsa **Abrir formulario relleno**.
- En Google Forms adjunta la foto del ticket (Google no permite rellenar esa pregunta desde un enlace) y pulsa **Enviar**.

## Para cambiar cosas

- La página de la app está en `app/src/main/assets/index.html`.
- Si cambia el formulario (preguntas u opciones), hay que actualizar los códigos `entry.` y las listas `DEPTS`, `PROVS` y `FUELS` de ese archivo.
- La lectura de tickets está en la función `parseTicket` de ese archivo: ahí se pueden añadir nombres de combustible o palabras clave de otras gasolineras.
