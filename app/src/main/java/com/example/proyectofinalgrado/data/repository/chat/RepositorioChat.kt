package com.example.proyectofinalgrado.data.repository.chat

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Gestiona conversaciones privadas entre dos usuarios.
 *
 * Firestore actua como origen de verdad y se escucha en tiempo real para que
 * la UI reciba mensajes y resumentes sin recargas manuales.
 */
class RepositorioChat(
    private val firestore: FirebaseFirestore
) {
    private val conversationsCollection = firestore.collection("conversations")
    private val usersCollection = firestore.collection("users")

    fun observarMensajes(
        currentUserId: String,
        friendUserId: String
    ): Flow<List<MensajeChat>> = callbackFlow {
        val conversationId = buildConversationId(currentUserId, friendUserId)
        val registration = conversationsCollection
            .document(conversationId)
            .collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                // Cada cambio remoto se traduce a una lista ya lista para UI.
                val mensajes = snapshot?.documents.orEmpty().mapNotNull { document ->
                    document.toObject(MensajeChatRemoto::class.java)?.aMensajeChat(
                        id = document.id,
                        conversationId = conversationId
                    )
                }
                trySend(mensajes)
            }

        awaitClose { registration.remove() }
    }

    fun observarConversaciones(currentUserId: String): Flow<List<ResumenConversacionChat>> = callbackFlow {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val registration = conversationsCollection
            .whereArrayContains("participantIds", currentUserId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val documentos = snapshot?.documents.orEmpty()
                scope.launch {
                    // Cada conversacion se enriquece con los datos visibles del
                    // otro participante para no depender solo del documento chat.
                    val conversaciones = documentos.mapNotNull { document ->
                        val conversacion = document.toObject(ConversacionChatRemota::class.java)
                            ?: return@mapNotNull null
                        val friendUserId = conversacion.participantIds
                            .firstOrNull { it != currentUserId }
                            ?: return@mapNotNull null
                        val participante = runCatching {
                            obtenerParticipante(friendUserId)
                        }.getOrNull()

                        ResumenConversacionChat(
                            conversationId = document.id,
                            friendUserId = friendUserId,
                            friendDisplayName = participante?.displayName
                                ?.ifBlank { conversacion.friendFallbackName(friendUserId) }
                                ?: conversacion.friendFallbackName(friendUserId),
                            friendUsername = participante?.username.orEmpty(),
                            friendPhotoUrl = participante?.photoUrl,
                            ultimoMensajePreview = conversacion.lastMessagePreview.ifBlank {
                                "Todavia no hay mensajes en esta conversacion."
                            },
                            ultimoMensajeSenderId = conversacion.lastMessageSenderId,
                            updatedAt = conversacion.updatedAt
                        )
                    }.sortedByDescending { it.updatedAt }
                    trySend(conversaciones)
                }
            }

        awaitClose {
            registration.remove()
            scope.coroutineContext.cancel()
        }
    }

    suspend fun obtenerParticipante(friendUserId: String): ParticipanteChat? {
        val snapshot = usersCollection.document(friendUserId).get().await()
        val usuario = snapshot.toObject(UsuarioChatRemoto::class.java) ?: return null
        return ParticipanteChat(
            userId = usuario.uid,
            displayName = usuario.displayName.ifBlank { usuario.username.ifBlank { "Jugador" } },
            username = usuario.username,
            photoUrl = usuario.photoUrl
        )
    }

    suspend fun enviarMensaje(
        currentUserId: String,
        friendUserId: String,
        cuerpo: String
    ) {
        val contenido = cuerpo.trim()
        require(contenido.isNotBlank()) { "Escribe un mensaje antes de enviarlo." }

        val conversationId = buildConversationId(currentUserId, friendUserId)
        val now = System.currentTimeMillis()
        val conversationRef = conversationsCollection.document(conversationId)
        val messageRef = conversationRef.collection("messages").document()

        // Primero se mantiene el resumen de la conversacion y luego se inserta
        // el mensaje individual para que la bandeja y el chat queden alineados.
        conversationRef.set(
            mapOf(
                "id" to conversationId,
                "participantIds" to listOf(currentUserId, friendUserId).sorted(),
                "lastMessagePreview" to contenido.take(120),
                "lastMessageSenderId" to currentUserId,
                "updatedAt" to now,
                "createdAt" to now
            ),
            SetOptions.merge()
        ).await()

        messageRef.set(
            mapOf(
                "senderUserId" to currentUserId,
                "recipientUserId" to friendUserId,
                "body" to contenido,
                "createdAt" to now
            )
        ).await()
    }

    private fun buildConversationId(userA: String, userB: String): String {
        return listOf(userA, userB).sorted().joinToString("__")
    }
}

/** Documento remoto de un mensaje individual dentro de una conversacion. */
private data class MensajeChatRemoto(
    val senderUserId: String = "",
    val recipientUserId: String = "",
    val body: String = "",
    val createdAt: Long = 0L
) {
    fun aMensajeChat(id: String, conversationId: String) = MensajeChat(
        id = id,
        conversationId = conversationId,
        senderUserId = senderUserId,
        recipientUserId = recipientUserId,
        cuerpo = body,
        createdAt = createdAt
    )
}

/** Datos minimos del participante usados para pintar cabeceras y previews. */
private data class UsuarioChatRemoto(
    val uid: String = "",
    val username: String = "",
    val displayName: String = "",
    val photoUrl: String? = null
)

/** Resumen remoto de la conversacion mostrado en la bandeja. */
private data class ConversacionChatRemota(
    val participantIds: List<String> = emptyList(),
    val lastMessagePreview: String = "",
    val lastMessageSenderId: String = "",
    val updatedAt: Long = 0L
) {
    /** Fallback visual si aun no se pudo resolver el perfil del otro usuario. */
    fun friendFallbackName(friendUserId: String): String {
        return "Jugador ${friendUserId.take(6)}"
    }
}
