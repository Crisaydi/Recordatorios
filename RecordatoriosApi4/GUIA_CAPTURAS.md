# Recorrido de pruebas - API 4

La guía ordena las evidencias; se acompaña paso a paso durante la ejecución. No contiene resultados aprobados por anticipado. Las pruebas finales deben ejecutarse sobre el APK release instalado.

## Configuración ya realizada en Firebase

1. App Android registrada con paquete com.example.recordatorios (captura recibida).
2. Correo electrónico/contraseña habilitado (captura recibida).
3. Reglas publicadas por usuario (captura recibida).
4. Simulador: usuarioA permite leer ruta propia; usuarioB rechaza leer ruta de usuarioA (capturas recibidas). Es una simulación de reglas, no el acceso real de dos cuentas desde la app.

## Compilar y firmar

5. Abrir RecordatoriosApi4, sincronizar Gradle y comprobar BUILD SUCCESSFUL. Para empezar, ejecutar debug y verificar la pantalla de acceso.
6. Crear clave local y generar APK release y AAB según FIRMA_RELEASE.md. Capturar build exitoso y archivos generados, sin contraseñas.
7. Instalar el APK release. En Mi cuenta capturar versión 4.0-rc1 (4), Candidata. Registrar hashes y fecha.

## Autenticación y aislamiento

8. Crear cuenta A desde “Crear una cuenta”, con un correo de prueba propio y una contraseña privada. No enviar la contraseña. Capturar pantalla de registro sin contraseña visible y luego sesión activa.
9. Crear “Preparar entrega API 4”, Estudio/Alta, descripción “Pruebas de sincronización”. Esperar sincronización. Capturar listado y documento en Firestore users/UID_A/reminders/CLAVE. Guardar UID_A y CLAVE para comparar.
10. Cerrar completamente y reabrir. Comprobar sesión y recordatorio; capturar. Rotar el formulario para comprobar que no se pierde mientras la sesión sigue activa.
11. Cerrar sesión, probar un acceso con contraseña incorrecta, capturar el error y luego registrar cuenta B desde la app. Comprobar que B no ve el recordatorio de A; capturar listado y cuenta B. No crear manualmente las cuentas si se quiere evidenciar registro desde la aplicación.
12. Copiar UID_A (visible en Mi cuenta o Firebase Authentication). Con B, abrir Cuenta, pegar UID_A en “Comprobar permisos” y pulsar “Probar acceso a otra cuenta”. Capturar respuesta de acceso ajeno rechazado del servicio. La consulta usa el SDK autenticado de B y no incorpora datos a Room.
13. Volver a A. Comprobar que reaparecen solamente sus datos. Para invalidez de sesión, al terminar las pruebas se puede inhabilitar temporalmente la cuenta de prueba en Firebase Authentication y volver a abrir con red. Debe pedir nuevo acceso. Rehabilitar después. No realizar sobre una cuenta ajena o con datos importantes.

## Cuatro escenarios de sincronización

14. Alta online: registro visible en Room (a través de la UI) y documento de Firestore con clave estable. Capturar listado y documento.
15. Edición online: renombrar a “Preparar entrega final API 4”. Capturar Firestore con el MISMO identificador de documento y el nuevo título. Consultar el detalle en la app.
16. Edición offline: activar modo avión, editar descripción a “Cambio realizado sin conexión”, guardar. Capturar “Pendiente de sincronización” y modo avión. Cerrar y reabrir todavía offline para demostrar persistencia local. El documento cloud debe seguir con el valor previo mientras no haya red.
17. Recuperación: desactivar modo avión, esperar o pulsar Sincronizar. Capturar el registro sincronizado y el documento cloud actualizado con la misma clave. Pulsar Sincronizar dos veces y comprobar que no se agregan copias.
18. Otro dispositivo: instalar el MISMO APK release en otro teléfono o emulador, ingresar con A y capturar el registro recuperado desde la nube. No cuenta como otro dispositivo cerrar y abrir la misma instalación. Si solo hay un teléfono, utilizar el emulador de Android Studio.
19. Opcional para completar CRUD cloud: eliminar una tarea de prueba, comprobar eliminado=true en Firestore y que desaparece también al sincronizar el segundo dispositivo.

## Estado técnico de cada escenario

| Escenario | Room | Firestore | Persona usuaria |
| --- | --- | --- | --- |
| Alta online | Inserta pendiente y confirma tras envío | Crea documento con UUID estable | Registro sincronizado |
| Edición online | Actualiza misma fila e incrementa revisión | Actualiza misma ruta | Nuevo contenido sin copia |
| Edición offline | Conserva modificación pendiente entre aperturas | Permanece contenido anterior | Disponible sin conexión |
| Vuelve la red | Confirma solo revisión enviada | Misma clave, contenido actualizado | Sincronizado sin duplicado |
| Segundo dispositivo | Crea filas a partir de la consulta del servidor | Mantiene copia por uid | Recupera sus recordatorios |

Room puede inspeccionarse con Database Inspector en debug como evidencia adicional; release no es depurable. No afirmar que se inspeccionó directamente Room si solamente se capturó la interfaz.

## Entrega

Proyecto final, reglas, configuración Firebase cliente, APK firmado validado, AAB firmado y PDF con resultados reales. No incluir keystore, contraseñas, local.properties, caches ni carpetas build completas. El repositorio debe corresponder al mismo código utilizado para generar los artefactos. No modificar el código después de identificar el commit y generar los archivos finales sin repetir la validación.
