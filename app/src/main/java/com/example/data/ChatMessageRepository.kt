package com.example.data

import kotlinx.coroutines.flow.Flow

class ChatMessageRepository(private val chatMessageDao: ChatMessageDao) {
    val allMessages: Flow<List<ChatMessage>> = chatMessageDao.getAllMessages()

    suspend fun insertMessage(message: ChatMessage) {
        chatMessageDao.insertMessage(message)
    }

    suspend fun clearAllMessages() {
        chatMessageDao.clearAllMessages()
    }
}
