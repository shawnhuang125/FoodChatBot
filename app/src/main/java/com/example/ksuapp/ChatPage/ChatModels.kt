package com.example.ksuapp.ChatPage

import com.example.ksuapp.Store_Data.StoreCardData

sealed interface MessageSegment

data class text(val content: String) : MessageSegment
data class storeCard(
    val content: String,
    val index: Int,
    val cardData: StoreCardData? = null,
    val isCompleted: Boolean = true
) : MessageSegment

data class ChatMessage(
    val role: String,
    val message: List<MessageSegment> = emptyList(),
    val pids: List<String> = emptyList()
)

data class WebSocketData(
    val text: String,
    val done: Boolean,
)
