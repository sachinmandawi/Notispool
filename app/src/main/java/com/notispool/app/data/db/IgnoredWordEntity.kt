package com.notispool.app.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ignored_words")
data class IgnoredWordEntity(
    @PrimaryKey val word: String,
    val createdAt: Long = System.currentTimeMillis()
)
