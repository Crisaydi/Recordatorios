# Firma y validación de la versión candidata

“Firmada” significa que Android verifica el instalador con un certificado y su clave privada. No es una firma manuscrita ni una firma jurídica. El nombre de la titular puede ser Cristina Ayelén Díaz.

## Crear la clave en la computadora de la estudiante

1. Android Studio > Build > Generate Signed App Bundle / APK.
2. Elegir APK y el módulo app. Seleccionar Create new para crear un keystore si no existe uno propio para esta aplicación.
3. Guardar `recordatorios-release.jks` FUERA del proyecto, por ejemplo en `C:/Users/TU_USUARIO/Firmas/`.
4. Elegir contraseñas propias, alias `recordatorios` y una vigencia de al menos 25 años. En el nombre del certificado se puede indicar Cristina Ayelén Díaz. Completar los campos que exija el asistente.
5. Conservar la clave y las contraseñas de forma privada y respaldarlas. No adjuntarlas al trabajo ni enviarlas por chat. No sacar capturas con contraseñas visibles.
6. Una vez creada la clave, cerrar el asistente si se va a compilar con la configuración reproducible del proyecto.
7. Copiar `keystore.properties.example` como `keystore.properties` en la raíz. Completar ruta, alias y contraseñas SOLO localmente. La ruta Windows debe usar barras `/`. El archivo ya está excluido de Git.

También se pueden proporcionar las variables de entorno RECORDATORIOS_STOREFILE, RECORDATORIOS_STOREPASSWORD, RECORDATORIOS_KEYALIAS y RECORDATORIOS_KEYPASSWORD. No es necesario utilizar ambos métodos.

## Generar los dos artefactos con la misma clave y configuración

Desde la terminal de Android Studio, situada en RecordatoriosApi4:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleRelease :app:bundleRelease
```

La tarea valida que se haya configurado una clave propia. No reemplazarla por la clave debug para cumplir la consigna.

Salidas:
- `app/build/outputs/apk/release/app-release.apk`
- `app/build/outputs/bundle/release/app-release.aab`

El APK se instala directamente. El AAB es el formato para distribución mediante herramientas como Google Play y no se abre como un APK en el teléfono. No hace falta publicar en Play para esta actividad.

## Instalar y comprobar el APK release

Debug y release tienen el mismo applicationId para usar la configuración Android registrada en Firebase. Si está instalada la debug, sincronizar primero todos los pendientes. Luego desinstalar la debug (se eliminarán sus datos locales) y abrir el APK release para instalarlo. La cuenta Firebase y los datos cloud permanecen; los datos locales sin enviar se perderían al desinstalar. No desinstalar la API 3 antes de guardar las evidencias o datos que se quieran conservar.

Instalar el APK generado, abrirlo desde el ícono y verificar en Mi cuenta: 4.0-rc1 (4), Candidata. Hacer las pruebas de GUIA_CAPTURAS.md con ese APK y conservar exactamente ese archivo validado. No recompilarlo después de probar para entregar otro distinto.

Registrar SHA-256 y tamaño:

```powershell
Get-FileHash .\app\build\outputs\apk\release\app-release.apk -Algorithm SHA256
Get-FileHash .\app\build\outputs\bundle\release\app-release.aab -Algorithm SHA256
```

Para comprobar el certificado con Android SDK Build Tools usar `apksigner verify --verbose --print-certs` sobre el APK. El AAB puede comprobarse con `jarsigner -verify -verbose -certs`. No se necesita revelar la contraseña para verificar la firma.

Registrar fecha, versión, variante release, commit utilizado, hashes y resultados en REGISTRO_RELEASE.md. Adjuntar APK y AAB al chat para verificar su contenido e integrarlos en el ZIP final. La clave privada y keystore.properties deben quedar afuera.
