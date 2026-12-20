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
            WHERE threadKey = :threadKey AND isDeleted = 0 AND trashedAt IS NULL
            ORDER BY postedAt DESC, id DESC LIMIT 1
        )
    """)
    suspend fun markLastDeleted(threadKey: String)

    @Query("UPDATE notifications SET isRead = 1 WHERE threadKey = :threadKey AND isRead = 0 AND trashedAt IS NULL")
    suspend fun markThreadRead(threadKey: String)

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id AND isRead = 0 AND trashedAt IS NULL")
    suspend fun markNotificationRead(id: Long)

    @Query("UPDATE notifications SET isRead = 1 WHERE isDigestMuted = 1 AND postedAt >= :startOfDayMs AND isRead = 0 AND trashedAt IS NULL")
    suspend fun markMutedTodayRead(startOfDayMs: Long)

    @Query("UPDATE notifications SET isRead = 1 WHERE isRead = 0 AND trashedAt IS NULL")
    suspend fun markAllRead()

    @Query("UPDATE notifications SET isRead = 1 WHERE id IN (:ids) AND isRead = 0 AND trashedAt IS NULL")
    suspend fun markIdsRead(ids: List<Long>)

    @Query("UPDATE notifications SET trashedAt = :trashedAt WHERE id = :id AND trashedAt IS NULL")
    suspend fun trashById(id: Long, trashedAt: Long)

    @Query("UPDATE notifications SET trashedAt = :trashedAt WHERE threadKey = :threadKey AND trashedAt IS NULL")
    suspend fun trashThread(threadKey: String, trashedAt: Long)

    @Query("UPDATE notifications SET trashedAt = NULL WHERE id = :id")
    suspend fun restoreById(id: Long)

    @Query("UPDATE notifications SET trashedAt = NULL WHERE trashedAt = :trashedAt")
    suspend fun restoreBatch(trashedAt: Long)

    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM notifications WHERE threadKey = :threadKey")
    suspend fun deleteThread(threadKey: String)

    @Query("DELETE FROM notifications WHERE trashedAt IS NOT NULL")
    suspend fun emptyTrash()

    @Query("DELETE FROM notifications WHERE trashedAt IS NOT NULL AND trashedAt < :cutoffMs")
    suspend fun purgeTrashOlderThan(cutoffMs: Long)

    @Query("DELETE FROM notifications WHERE trashedAt IS NULL AND postedAt < :cutoffMs")
    suspend fun purgeOlderThan(cutoffMs: Long)

    @Query("DELETE FROM notifications")
    suspend fun clearAll()

    @Query("SELECT * FROM notifications WHERE trashedAt IS NULL ORDER BY postedAt DESC LIMIT 2000")
    suspend fun getAllForExport(): List<NotificationEntity>

    @Query("SELECT * FROM notifications WHERE trashedAt IS NOT NULL ORDER BY trashedAt DESC, postedAt DESC LIMIT 500")
    fun observeTrashed(): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE trashedAt IS NOT NULL")
    fun observeTrashedCount(): Flow<Int>

    @Query("SELECT postedAt FROM notifications WHERE trashedAt IS NULL AND postedAt >= :sinceMs ORDER BY postedAt ASC")
    fun observeTimestampsSince(sinceMs: Long): Flow<List<Long>>

    @Query("SELECT * FROM notifications WHERE trashedAt IS NULL ORDER BY postedAt DESC LIMIT 600")
    fun observeFeed(): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM notifications WHERE trashedAt IS NULL AND postedAt >= :startOfDayMs ORDER BY postedAt DESC")
    fun observeTodayItems(startOfDayMs: Long): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM notifications WHERE threadKey = :threadKey AND trashedAt IS NULL ORDER BY postedAt ASC")
    fun observeThread(threadKey: String): Flow<List<NotificationEntity>>

    @Query("""
        SELECT
            n.threadKey AS threadKey,
            n.packageName AS packageName,
            n.appLabel AS appLabel,
            n.title AS title,
            n.text AS lastText,
            n.postedAt AS lastPostedAt,
            (SELECT COUNT(*) FROM notifications d WHERE d.threadKey = n.threadKey AND d.isDeleted = 1 AND d.trashedAt IS NULL) AS deletedCount,
            (SELECT COUNT(*) FROM notifications u WHERE u.threadKey = n.threadKey AND u.isRead = 0 AND u.trashedAt IS NULL) AS unreadCount,
            (SELECT COUNT(*) FROM notifications ud WHERE ud.threadKey = n.threadKey AND ud.isRead = 0 AND ud.isDeleted = 1 AND ud.trashedAt IS NULL) AS unreadDeletedCount,
            n.category AS category,
            COALESCE(tr.pinned, 0) AS isPinned,
            COALESCE(tr.muted, 0) AS isMuted
        FROM notifications n
        LEFT JOIN thread_rules tr ON n.threadKey = tr.threadKey
        WHERE n.isChat = 1 AND n.trashedAt IS NULL
          AND n.id = (
              SELECT n2.id FROM notifications n2
              WHERE n2.threadKey = n.threadKey AND n2.isChat = 1 AND n2.trashedAt IS NULL
              ORDER BY n2.postedAt DESC, n2.id DESC LIMIT 1
          )
        ORDER BY COALESCE(tr.pinned, 0) DESC, n.postedAt DESC
    """)
    fun observeChatThreads(): Flow<List<ThreadSummary>>

    @Query("SELECT COUNT(*) FROM notifications WHERE trashedAt IS NULL")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM notifications WHERE trashedAt IS NULL AND postedAt >= :startOfDayMs")
    fun observeTodayCount(startOfDayMs: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM notifications WHERE trashedAt IS NULL AND postedAt >= :startOfDayMs")
    suspend fun getTodayCountSince(startOfDayMs: Long): Int

    @Query("SELECT COUNT(*) FROM notifications WHERE trashedAt IS NULL AND isDeleted = 1")
    fun observeDeletedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM notifications WHERE trashedAt IS NULL AND isDeleted = 1 AND postedAt >= :startOfDayMs")
    fun observeDeletedCountSince(startOfDayMs: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM notifications WHERE trashedAt IS NULL AND isDeleted = 1")
    suspend fun getDeletedCountSync(): Int

    @Query("SELECT COUNT(*) FROM notifications WHERE trashedAt IS NULL AND isMatched = 1")
    fun observeMatchedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM notifications WHERE trashedAt IS NULL AND isMatched = 1 AND postedAt >= :startOfDayMs")
    fun observeMatchedCountSince(startOfDayMs: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM notifications WHERE trashedAt IS NULL AND isDigestMuted = 1 AND postedAt >= :startOfDayMs")
    fun observeMutedTodayCount(startOfDayMs: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM notifications WHERE trashedAt IS NULL AND isDigestMuted = 1 AND postedAt >= :startOfDayMs")
    suspend fun getMutedCountSince(startOfDayMs: Long): Int

    @Query("""
        SELECT COUNT(*) FROM notifications n
        LEFT JOIN thread_rules tr ON n.threadKey = tr.threadKey
        WHERE n.trashedAt IS NULL AND n.isChat = 1 AND n.isRead = 0 AND COALESCE(tr.muted, 0) = 0
    """)
    fun observeUnreadChatCount(): Flow<Int>

    @Query("""
        SELECT COUNT(*) FROM notifications n
        LEFT JOIN thread_rules tr ON n.threadKey = tr.threadKey
        WHERE n.trashedAt IS NULL AND n.isChat = 0 AND n.isRead = 0 AND COALESCE(tr.muted, 0) = 0
    """)
    fun observeUnreadFeedCount(): Flow<Int>

    @Query("""
        SELECT COUNT(*) FROM notifications n
        LEFT JOIN thread_rules tr ON n.threadKey = tr.threadKey
        WHERE n.trashedAt IS NULL AND n.isDigestMuted = 1 AND n.postedAt >= :startOfDayMs AND n.isRead = 0 AND COALESCE(tr.muted, 0) = 0
    """)
    fun observeUnreadMutedTodayCount(startOfDayMs: Long): Flow<Int>

    @Query("""
        SELECT COUNT(*) FROM notifications n
        LEFT JOIN thread_rules tr ON n.threadKey = tr.threadKey
        WHERE n.trashedAt IS NULL AND n.isRead = 0 AND COALESCE(tr.muted, 0) = 0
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
            (SELECT COUNT(*) FROM notifications n WHERE n.packageName = r.packageName AND n.trashedAt IS NULL AND n.postedAt >= :startOfDayMs) AS todayCount,
            (SELECT COUNT(*) FROM notifications n WHERE n.packageName = r.packageName AND n.trashedAt IS NULL) AS totalCount,
            (SELECT COUNT(*) FROM notifications n WHERE n.packageName = r.packageName AND n.trashedAt IS NULL AND n.isDeleted = 1) AS deletedCount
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
