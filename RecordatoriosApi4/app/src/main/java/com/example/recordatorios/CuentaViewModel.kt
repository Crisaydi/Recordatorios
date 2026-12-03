package com.example.recordatorios

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*

class CuentaViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as AplicacionRecordatorios
    val sesion = app.cuentas.estado
    fun ingresar(correo: String, clave: String, registro: Boolean) {
        viewModelScope.launch { app.cuentas.ingresar(correo, clave, registro) }
    }
    fun salir() = app.cuentas.salir()
    fun validar() { viewModelScope.launch { app.cuentas.validarSesion() } }
}
