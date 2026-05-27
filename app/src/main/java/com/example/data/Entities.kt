package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chats")
data class Chat(
    @PrimaryKey val id: String,
    val name: String,
    val avatarUrl: String,
    val type: String, // "user", "bot", "group", "channel"
    val description: String,
    val lastMessage: String,
    val lastMessageTime: Long,
    val unreadCount: Int = 0
)

@Entity(tableName = "messages")
data class Message(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val chatId: String,
    val senderName: String,
    val isMe: Boolean,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val fileName: String? = null,
    val fileType: String? = null, // "image", "document", "audio"
    val fileSize: Long? = null,
    val filePath: String? = null,
    val isDownloaded: Boolean = false,
    val downloadProgress: Float = 0f,
    val isSent: Boolean = true
)
