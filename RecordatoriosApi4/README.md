# Recordatorios - Actividad 4

Cristina Ayelén Díaz - Programación Mobile - Teclab.

Evolución de la API 3: Kotlin/Compose, ViewModel, Room y DataStore, con Firebase Authentication y Cloud Firestore. Versión 4.0-rc1 (versionCode 4).

## Abrir y ejecutar

1. Extraer la carpeta completa `RecordatoriosApi4`, conservando la API 3 como respaldo.
2. Android Studio > File > Open > seleccionar `RecordatoriosApi4` (contiene settings.gradle.kts).
3. Sincronizar Gradle. Se mantienen AGP 9.4.1, Gradle 9.6 y SDK 37 de la API 3 que compiló en la computadora del proyecto.
4. `app/google-services.json` ya corresponde a `recordatorios-api-4` y `com.example.recordatorios`.
5. Firebase Console: Authentication por correo/contraseña habilitado; Firestore `(default)` con las reglas de `firestore.rules` publicadas.
6. Ejecutar app en debug para verificar compilación y acceso. No se necesita una clave de firma privada para debug.
7. Crear una cuenta desde la app y un recordatorio. Al sincronizar se genera `users/{uid}/reminders/{clave}`.
8. Antes de entregar, generar e instalar la versión release siguiendo `FIRMA_RELEASE.md`. Realizar el recorrido de `GUIA_CAPTURAS.md` sobre el APK release.

## Organización

- `datos/AutenticacionRepositorio.kt`: registro, acceso, estado de sesión, validación y salida.
- `datos/FuenteFirestore.kt`: fuente remota, DTO, mapeos y prueba real de autorización.
- `RepositorioFirebase.kt`: coordinación local-first y pendientes de la cuenta.
- `datos/BaseRecordatorios.kt`: entidad y DAO reutilizados de API 3. Un archivo Room por uid, con nombre derivado mediante SHA-256.
- `datos/AislamientoCuenta.kt`: nombre estable de archivo privado por cuenta.
- `CuentaViewModel.kt`, `PantallasCuenta.kt`: estados de autenticación y cuenta. Las pantallas no invocan Firebase.
- `NavegacionRecordatorios.kt`, `RecordatoriosViewModel.kt`: pantallas y operaciones de recordatorios reutilizadas.
- `firestore.rules`: autorización por uid, idéntica a las reglas publicadas en la consola.

## Persistencia y sesión

Room es la única fuente de recordatorios de la interfaz. Los registros se guardan primero allí y se marcan pendientes. Los archivos de cada cuenta quedan en el almacenamiento privado de la app al cerrar sesión y vuelven a estar disponibles al ingresar con el mismo uid. Los ViewModels y la navegación de la sesión anterior se descartan al cambiar de cuenta. No se presenta el listado sin autenticar.

La base anónima de API 3 se conserva aparte; no se asigna su contenido a la primera cuenta que ingresa. DataStore mantiene preferencias generales del dispositivo (tema, orden, filtro), sin credenciales ni recordatorios. Firebase administra su propia sesión; no copiamos contraseñas ni tokens en preferencias. Las contraseñas de la pantalla se conservan solamente en memoria y se vacían al enviar. Backup y transferencia automática de datos locales se excluyen. Esto usa la protección del sandbox de Android; no se afirma que la base tenga cifrado adicional propio.

La sesión se valida al volver al primer plano. Sin red, se permite utilizar la identidad local existente del proveedor; la revocación remota solo se puede detectar al volver a contactar el servicio. Una sesión inválida obliga a volver a ingresar.

## Sincronización

Una clave UUID estable identifica el documento. `set` sobre la misma ruta permite reintentar sin generar copias. Solo se confirma en Room la revisión efectivamente enviada. Las solicitudes se agrupan en un canal conflado con un único consumidor. El listener remoto pide actualizar Room; la UI sigue observando Room. Se consulta Firestore con Source.SERVER y se utiliza caché en memoria, para que una segunda caché persistente no reemplace la cola local por cuenta.

El borrado se representa como `eliminado=true` en Room y Firestore, para propagarlo a otro dispositivo. Los documentos borrados no aparecen en el listado. La política para ediciones concurrentes es última escritura aceptada por el servidor; no se fusionan campos ni se promete resolución avanzada de conflictos. Un local pendiente no se sobrescribe al importar. La revisión es un contador local para confirmar pendientes, no un reloj global entre dispositivos.

Se sincroniza al abrir con sesión, al recuperar conectividad con el proceso activo, al modificar y mediante Sincronizar / Reintentar. No se implementa ejecución de fondo con el proceso cerrado. Un cambio con modo avión queda en Room y se retomará al abrir la aplicación con conexión.

## Ambientes y release

Debug y release se distinguen por Build Types: sufijo de versión `-debug` y etiqueta Desarrollo frente a Candidata. Ambos utilizan el único proyecto Firebase académico configurado; no se representan como infraestructuras independientes. No se necesitan Product Flavors para este alcance. El release es no depurable y requiere firma privada; falla de forma explícita si no se configuró. La clave y sus contraseñas no se distribuyen ni se suben a Git. La configuración Firebase incluida identifica una app cliente; no contiene una cuenta de servicio ni una clave privada administrativa.

## Verificación

- Comprobado en preparación: nueve consultas SQL válidas y confirmación por revisión/borrado pendiente con `python tools/verificar_sql.py`.
- Código y pruebas agregados para aislamiento de archivos por cuenta y mapeo remoto.
- La compilación Android no se pudo ejecutar en el entorno de preparación: la descarga de Gradle está bloqueada por red. No se afirma que esté aprobada. Verificar en Android Studio y corregir cualquier error antes de firmar.
- Las capturas de Firebase recibidas comprueban Authentication habilitado, reglas publicadas y lecturas simuladas permitida/denegada. La prueba real de dos cuentas, los escenarios cloud y el APK release todavía requieren ejecución en el teléfono.

Comandos desde la terminal de Android Studio:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
.\gradlew.bat :app:connectedDebugAndroidTest
# Solo después de configurar firma:
.\gradlew.bat :app:assembleRelease :app:bundleRelease
```

Los tests de API 3 sobre Retrofit se conservan como regresión de ese componente legado; la app activa utiliza RepositorioFirebase. Las pruebas nuevas se identifican como AislamientoCuentaTest.

## Repositorio

https://github.com/Crisaydi/Recordatorios

Crisaydi es la cuenta académica y DameCroft es la cuenta de proyectos personales; ambas pertenecen a la estudiante. Los cambios de esta versión deben publicarse y comprobarse antes de la entrega. Este ZIP no implica que GitHub esté actualizado.
