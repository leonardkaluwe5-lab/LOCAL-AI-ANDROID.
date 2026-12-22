
package com.leonard.localai

data class ChatMessage(
    val id: Long,
    val role: String,
    val message: String,
    val timestamp: Long
)
