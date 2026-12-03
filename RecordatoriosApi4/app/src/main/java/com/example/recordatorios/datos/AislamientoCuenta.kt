package com.example.recordatorios.datos
import java.security.MessageDigest
// No se utiliza el uid como ruta directa. Cada cuenta tiene su propio archivo privado.
fun nombreBaseCuenta(uid: String): String {
    require(uid.isNotBlank())
    val hash = MessageDigest.getInstance("SHA-256").digest(uid.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it.toInt() and 255) }
    return "recordatorios_api4_$hash.db"
}
