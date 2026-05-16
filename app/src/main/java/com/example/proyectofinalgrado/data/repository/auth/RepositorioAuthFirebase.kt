package com.example.proyectofinalgrado.data.repository.auth

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.ClearCredentialException
import com.example.proyectofinalgrado.BuildConfig
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Encapsula el acceso a Firebase Auth y Google Sign-In.
 *
 * Expone la sesion como flujo para que la UI reaccione automaticamente a
 * cambios de login, logout o restauracion de sesion.
 */
class RepositorioAuthFirebase(
    private val firebaseAuth: FirebaseAuth
) {
    private val googleCredentialType = "com.google.android.libraries.identity.googleid.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL"

    val currentUserId: String?
        get() = firebaseAuth.currentUser?.uid

    /**
     * Convierte el listener tradicional de Firebase en un Flow mas comodo de
     * consumir desde ViewModels.
     */
    fun observarSesion(): Flow<EstadoSesion> = callbackFlow {
        trySend(firebaseAuth.currentUser.aEstadoSesion())
        val listener = FirebaseAuth.AuthStateListener { auth ->
            trySend(auth.currentUser.aEstadoSesion())
        }
        firebaseAuth.addAuthStateListener(listener)
        awaitClose {
            firebaseAuth.removeAuthStateListener(listener)
        }
    }

    suspend fun registrarConEmail(email: String, password: String) {
        firebaseAuth.createUserWithEmailAndPassword(email.trim(), password).await()
    }

    suspend fun iniciarSesionConEmail(email: String, password: String) {
        firebaseAuth.signInWithEmailAndPassword(email.trim(), password).await()
    }

    suspend fun iniciarSesionConGoogle(context: Context) {
        val webClientId = BuildConfig.FIREBASE_WEB_CLIENT_ID
        require(webClientId.isNotBlank()) {
            "Falta configurar firebase.webClientId en local.properties."
        }

        // Credential Manager solicita la cuenta Google y devuelve una credencial
        // que despues se intercambia por una sesion real de Firebase.
        val credentialManager = CredentialManager.create(context)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setServerClientId(webClientId)
            .setFilterByAuthorizedAccounts(false)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        val response = credentialManager.getCredential(context, request)
        autenticarRespuestaGoogle(response)
    }

    private suspend fun autenticarRespuestaGoogle(response: GetCredentialResponse) {
        val credential = response.credential
        if (credential.type != googleCredentialType) {
            throw IllegalStateException("La credencial recibida no es valida para Google Sign-In.")
        }
        val googleIdTokenCredential = try {
            GoogleIdTokenCredential.createFrom(credential.data)
        } catch (error: GoogleIdTokenParsingException) {
            throw IllegalStateException("No se pudo interpretar el token de Google.", error)
        }
        val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
        firebaseAuth.signInWithCredential(firebaseCredential).await()
    }

    suspend fun cerrarSesion(context: Context) {
        firebaseAuth.signOut()
        val credentialManager = CredentialManager.create(context)
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (_: ClearCredentialException) {
            // No bloqueamos el logout si Credential Manager no puede limpiar su estado local.
        }
    }

    /** Traduce el usuario de Firebase a un estado de sesion sencillo para la app. */
    private fun com.google.firebase.auth.FirebaseUser?.aEstadoSesion(): EstadoSesion {
        return if (this == null) {
            EstadoSesion.NoAutenticado
        } else {
            EstadoSesion.Autenticado(
                uid = uid,
                email = email,
                displayName = displayName,
                photoUrl = photoUrl?.toString()
            )
        }
    }
}
