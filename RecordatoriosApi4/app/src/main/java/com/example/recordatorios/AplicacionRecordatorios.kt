package com.example.recordatorios

import android.app.Application
import com.example.recordatorios.datos.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.*

class AplicacionRecordatorios : Application() {
    private var actual: RepositorioFirebase? = null
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val red by lazy { Conectividad(this) }
    private val preferencias by lazy { PreferenciasRepositorio(this) }
    private val cloud by lazy {
        FirebaseFirestore.getInstance().apply {
            // Room es la fuente offline y de pendientes. Evitar otra caché persistente compartida entre cuentas.
            firestoreSettings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build()).build()
        }
    }
    val cuentas by lazy { AutenticacionRepositorio(auth) { cerrarRepositorio() } }
    @Synchronized private fun cerrarRepositorio() { actual?.cerrar(); actual = null }
    @Synchronized fun repositorioPara(uid: String): RepositorioFirebase {
        check(auth.currentUser?.uid == uid)
        actual?.takeIf { it.uid == uid }?.let { return it }
        cerrarRepositorio()
        return RepositorioFirebase(BaseRecordatorios.paraCuenta(this, uid), preferencias,
            FuenteFirestore(cloud, uid), auth, uid, red) {
                cuentas.salir("La sesión ya no es válida. Iniciá sesión nuevamente.")
            }.also { actual = it }
    }
}
