package com.notispool.app.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_rules")
data class AppRuleEntity(
    @PrimaryKey val packageName: String,
    val appLabel: String,
    val saveEnabled: Boolean = false,
    val digestMuted: Boolean = false,
    val dismissFromShade: Boolean = false,
    val lastSeenAt: Long = System.currentTimeMillis()
)
