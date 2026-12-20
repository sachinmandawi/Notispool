package com.notispool.app.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "notifications",
    indices = [
        Index(value = ["threadKey"]),
        Index(value = ["postedAt"]),
        Index(value = ["packageName"]),
        Index(value = ["dedupHash"], unique = true)
    ]
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val packageName: String,
    val appLabel: String,
    val threadKey: String,
    val title: String,
    val text: String,
    val postedAt: Long,
    val dedupHash: String,
    val isChat: Boolean = false,
    val isDeleted: Boolean = false,
    val isStarred: Boolean = false,
    val isRead: Boolean = false,
    val isDigestMuted: Boolean = false,
    val isMatched: Boolean = false,
    val category: String = "system",
    val trashedAt: Long? = null
)
