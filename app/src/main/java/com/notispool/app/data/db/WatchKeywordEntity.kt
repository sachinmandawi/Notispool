package com.notispool.app.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "watch_keywords")
data class WatchKeywordEntity(
    @PrimaryKey val keyword: String,
    val createdAt: Long = System.currentTimeMillis()
)
