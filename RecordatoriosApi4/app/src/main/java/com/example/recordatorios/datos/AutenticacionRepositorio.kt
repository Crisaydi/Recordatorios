package com.example.recordatorios.datos

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.tasks.await

data class SesionUiState(val uid: String? = null, val correo: String = "",
    val procesando: Boolean = false, val error: String? = null, val generacion: Long = 0)

// Firebase administra las credenciales y su persistencia. La aplicación no las copia a DataStore.
class AutenticacionRepositorio(private val auth: FirebaseAuth,
    private val alCambiarCuenta: () -> Unit) {
    private val _estado = MutableStateFlow(SesionUiState())
    val estado = _estado.asStateFlow()
    init {
        auth.addAuthStateListener { publicarUsuario() }
        publicarUsuario()
    }
    private fun publicarUsuario() {
        val usuario = auth.currentUser
        val previo = _estado.value
        if (previo.uid != usuario?.uid) {
            alCambiarCuenta()
            _estado.value = SesionUiState(usuario?.uid, usuario?.email.orEmpty(), generacion = previo.generacion + 1)
        }
    }
    suspend fun ingresar(correo: String, clave: String, registro: Boolean) {
        if (_estado.value.procesando) return
        _estado.update { it.copy(procesando = true, error = null) }
        try {
            if (registro) auth.createUserWithEmailAndPassword(correo.trim(), clave).await()
            else auth.signInWithEmailAndPassword(correo.trim(), clave).await()
            publicarUsuario()
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { _estado.update { it.copy(error = mensaje(e)) } }
        finally { _estado.update { it.copy(procesando = false) } }
    }
    fun salir(mensaje: String? = null) {
        alCambiarCuenta() // detener repositorio antes de cambiar las credenciales
        auth.signOut()
        val generacion = _estado.value.generacion + 1
        _estado.value = SesionUiState(error = mensaje, generacion = generacion)
    }
    suspend fun validarSesion() {
        val usuario = auth.currentUser ?: return
        try {
            usuario.reload().await()
            if (auth.currentUser?.uid == usuario.uid) usuario.getIdToken(true).await()
        } catch (e: CancellationException) { throw e }
        catch (e: FirebaseAuthInvalidUserException) {
            if (auth.currentUser?.uid == usuario.uid) salir("La sesión ya no es válida. Iniciá sesión nuevamente.")
        } catch (_: Exception) {
            // La falta de red no invalida por sí sola la sesión local del proveedor.
        }
    }
    private fun mensaje(e: Exception): String = when(e) {
        is FirebaseAuthUserCollisionException -> "Ya existe una cuenta con ese correo. Probá iniciar sesión."
        is FirebaseAuthWeakPasswordException -> "La contraseña no cumple los requisitos de seguridad del servicio."
        is FirebaseAuthInvalidCredentialsException, is FirebaseAuthInvalidUserException -> "No se pudo acceder. Revisá el correo y la contraseña."
        is FirebaseNetworkException -> "No hay conexión con el servicio de acceso. Reintentá cuando tengas red."
        is FirebaseTooManyRequestsException -> "Se realizaron muchos intentos. Esperá unos minutos y volvé a probar."
        else -> "No se pudo completar el acceso. Volvé a intentarlo."
    }
}
