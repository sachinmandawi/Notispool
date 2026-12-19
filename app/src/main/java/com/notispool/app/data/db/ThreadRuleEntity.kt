package com.notispool.app.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "thread_rules")
data class ThreadRuleEntity(
    @PrimaryKey val threadKey: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val pinned: Boolean = false,
    val muted: Boolean = false,
    val excluded: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)
