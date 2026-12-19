package com.notispool.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class ThreadSummary(
    val threadKey: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val lastText: String,
    val lastPostedAt: Long,
    val deletedCount: Int,
    val unreadCount: Int,
    val unreadDeletedCount: Int,
    val category: String,
    val isPinned: Boolean,
    val isMuted: Boolean
)

data class AppRuleCount(
    val packageName: String,
    val appLabel: String,
    val saveEnabled: Boolean,
    val digestMuted: Boolean,
    val dismissFromShade: Boolean,
    val todayCount: Int,
    val totalCount: Int,
    val deletedCount: Int
)

@Dao
interface NotificationDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: NotificationEntity): Long

    @Transaction
    suspend fun insertAll(items: List<NotificationEntity>): Int {
        var inserted = 0
        for (item in items) {
            if (insert(item) > 0L) inserted++
        }
        return inserted
    }

    @Query("""
        UPDATE notifications SET isDeleted = 1, isRead = 0
        WHERE id = (
            SELECT id FROM notifications
            WHERE threadKey = :threadKey AND isDeleted = 0
            ORDER BY postedAt DESC LIMIT 1
        )
    """)
    suspend fun markLastDeleted(threadKey: String)

    @Query("UPDATE notifications SET isRead = 1 WHERE threadKey = :threadKey AND isRead = 0")
    suspend fun markThreadRead(threadKey: String)

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id AND isRead = 0")
    suspend fun markNotificationRead(id: Long)

    @Query("UPDATE notifications SET isRead = 1 WHERE isDigestMuted = 1 AND postedAt >= :startOfDayMs AND isRead = 0")
    suspend fun markMutedTodayRead(startOfDayMs: Long)

    @Query("UPDATE notifications SET isRead = 1 WHERE isRead = 0")
    suspend fun markAllRead()

    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM notifications WHERE threadKey = :threadKey")
    suspend fun deleteThread(threadKey: String)

    @Query("DELETE FROM notifications WHERE postedAt < :cutoffMs")
    suspend fun purgeOlderThan(cutoffMs: Long)

    @Query("DELETE FROM notifications")
    suspend fun clearAll()

    @Query("SELECT * FROM notifications ORDER BY postedAt DESC LIMIT 2000")
    suspend fun getAllForExport(): List<NotificationEntity>

    @Query("SELECT postedAt FROM notifications WHERE postedAt >= :sinceMs ORDER BY postedAt ASC")
    fun observeTimestampsSince(sinceMs: Long): Flow<List<Long>>

    @Query("SELECT * FROM notifications ORDER BY postedAt DESC LIMIT 600")
    fun observeFeed(): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM notifications WHERE threadKey = :threadKey ORDER BY postedAt ASC")
    fun observeThread(threadKey: String): Flow<List<NotificationEntity>>

    @Query("""
        SELECT
            n.threadKey AS threadKey,
            n.packageName AS packageName,
            n.appLabel AS appLabel,
            n.title AS title,
            n.text AS lastText,
            n.postedAt AS lastPostedAt,
            (SELECT COUNT(*) FROM notifications d WHERE d.threadKey = n.threadKey AND d.isDeleted = 1) AS deletedCount,
            (SELECT COUNT(*) FROM notifications u WHERE u.threadKey = n.threadKey AND u.isRead = 0) AS unreadCount,
            (SELECT COUNT(*) FROM notifications ud WHERE ud.threadKey = n.threadKey AND ud.isRead = 0 AND ud.isDeleted = 1) AS unreadDeletedCount,
            n.category AS category,
            COALESCE(tr.pinned, 0) AS isPinned,
            COALESCE(tr.muted, 0) AS isMuted
        FROM notifications n
        INNER JOIN (
            SELECT threadKey, MAX(id) AS maxId
            FROM notifications
            WHERE isChat = 1
            GROUP BY threadKey
        ) latest ON n.id = latest.maxId
        LEFT JOIN thread_rules tr ON n.threadKey = tr.threadKey
        ORDER BY COALESCE(tr.pinned, 0) DESC, n.postedAt DESC
    """)
    fun observeChatThreads(): Flow<List<ThreadSummary>>

    @Query("SELECT COUNT(*) FROM notifications")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM notifications WHERE postedAt >= :startOfDayMs")
    fun observeTodayCount(startOfDayMs: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM notifications WHERE postedAt >= :startOfDayMs")
    suspend fun getTodayCountSince(startOfDayMs: Long): Int

    @Query("SELECT COUNT(*) FROM notifications WHERE isDeleted = 1")
    fun observeDeletedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM notifications WHERE isDeleted = 1")
    suspend fun getDeletedCountSync(): Int

    @Query("SELECT COUNT(*) FROM notifications WHERE isMatched = 1")
    fun observeMatchedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM notifications WHERE isDigestMuted = 1 AND postedAt >= :startOfDayMs")
    fun observeMutedTodayCount(startOfDayMs: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM notifications WHERE isDigestMuted = 1 AND postedAt >= :startOfDayMs")
    suspend fun getMutedCountSince(startOfDayMs: Long): Int

    @Query("""
        SELECT COUNT(*) FROM notifications n
        LEFT JOIN thread_rules tr ON n.threadKey = tr.threadKey
        WHERE n.isChat = 1 AND n.isRead = 0 AND COALESCE(tr.muted, 0) = 0
    """)
    fun observeUnreadChatCount(): Flow<Int>

    @Query("""
        SELECT COUNT(*) FROM notifications n
        LEFT JOIN thread_rules tr ON n.threadKey = tr.threadKey
        WHERE n.isChat = 0 AND n.isRead = 0 AND COALESCE(tr.muted, 0) = 0
    """)
    fun observeUnreadFeedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM notifications WHERE isDigestMuted = 1 AND postedAt >= :startOfDayMs AND isRead = 0")
    fun observeUnreadMutedTodayCount(startOfDayMs: Long): Flow<Int>

    @Query("""
        SELECT COUNT(*) FROM notifications n
        LEFT JOIN thread_rules tr ON n.threadKey = tr.threadKey
        WHERE n.isRead = 0 AND COALESCE(tr.muted, 0) = 0
    """)
    suspend fun getUnreadCountSync(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRuleIfMissing(rule: AppRuleEntity)

    @Query("SELECT * FROM app_rules WHERE packageName = :packageName LIMIT 1")
    suspend fun getRule(packageName: String): AppRuleEntity?

    @Query("""
        UPDATE app_rules SET appLabel = :appLabel, lastSeenAt = :seenAt
        WHERE packageName = :packageName
    """)
    suspend fun touchRule(packageName: String, appLabel: String, seenAt: Long)

    @Query("UPDATE app_rules SET saveEnabled = :enabled WHERE packageName = :packageName")
    suspend fun setSaveEnabled(packageName: String, enabled: Boolean)

    @Query("UPDATE app_rules SET digestMuted = :muted WHERE packageName = :packageName")
    suspend fun setDigestMuted(packageName: String, muted: Boolean)

    @Query("UPDATE app_rules SET dismissFromShade = :dismiss WHERE packageName = :packageName")
    suspend fun setDismissFromShade(packageName: String, dismiss: Boolean)

    @Query("""
        SELECT
            r.packageName AS packageName,
            r.appLabel AS appLabel,
            r.saveEnabled AS saveEnabled,
            r.digestMuted AS digestMuted,
            r.dismissFromShade AS dismissFromShade,
            (SELECT COUNT(*) FROM notifications n WHERE n.packageName = r.packageName AND n.postedAt >= :startOfDayMs) AS todayCount,
            (SELECT COUNT(*) FROM notifications n WHERE n.packageName = r.packageName) AS totalCount,
            (SELECT COUNT(*) FROM notifications n WHERE n.packageName = r.packageName AND n.isDeleted = 1) AS deletedCount
        FROM app_rules r
        ORDER BY totalCount DESC, todayCount DESC, r.lastSeenAt DESC
    """)
    fun observeAppRules(startOfDayMs: Long): Flow<List<AppRuleCount>>

    @Query("SELECT * FROM watch_keywords ORDER BY createdAt DESC")
    fun observeWatchKeywords(): Flow<List<WatchKeywordEntity>>

    @Query("SELECT keyword FROM watch_keywords")
    suspend fun getWatchKeywordsSync(): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addWatchKeyword(entity: WatchKeywordEntity)

    @Query("DELETE FROM watch_keywords WHERE keyword = :keyword")
    suspend fun deleteWatchKeyword(keyword: String)

    @Query("SELECT * FROM ignored_words ORDER BY createdAt DESC")
    fun observeIgnoredWords(): Flow<List<IgnoredWordEntity>>

    @Query("SELECT word FROM ignored_words")
    suspend fun getIgnoredWordsSync(): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addIgnoredWord(entity: IgnoredWordEntity)

    @Query("DELETE FROM ignored_words WHERE word = :word")
    suspend fun deleteIgnoredWord(word: String)

    @Query("SELECT * FROM thread_rules WHERE threadKey = :threadKey LIMIT 1")
    suspend fun getThreadRule(threadKey: String): ThreadRuleEntity?

    @Query("SELECT * FROM thread_rules WHERE threadKey = :threadKey LIMIT 1")
    fun observeThreadRule(threadKey: String): Flow<ThreadRuleEntity?>

    @Query("SELECT * FROM thread_rules WHERE excluded = 1 ORDER BY updatedAt DESC")
    fun observeExcludedThreadRules(): Flow<List<ThreadRuleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertThreadRule(rule: ThreadRuleEntity)
}
