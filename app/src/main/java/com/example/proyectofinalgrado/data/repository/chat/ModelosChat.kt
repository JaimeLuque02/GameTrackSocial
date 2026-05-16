package com.example.proyectofinalgrado.data.repository.chat

/**
 * Datos publicos del otro usuario implicado en una conversacion o mensaje.
 */
data class ParticipanteChat(
    val userId: String,
    val displayName: String,
    val username: String,
    val photoUrl: String?
)

/**
 * Modelo de dominio para cada mensaje individual del chat privado.
 */
data class MensajeChat(
    val id: String,
    val conversationId: String,
    val senderUserId: String,
    val recipientUserId: String,
    val cuerpo: String,
    val createdAt: Long
)

/**
 * Resumen ligero de una conversacion para poblar la bandeja de mensajes.
 */
data class ResumenConversacionChat(
    val conversationId: String,
    val friendUserId: String,
    val friendDisplayName: String,
    val friendUsername: String,
    val friendPhotoUrl: String?,
    val ultimoMensajePreview: String,
    val ultimoMensajeSenderId: String,
    val updatedAt: Long
)
