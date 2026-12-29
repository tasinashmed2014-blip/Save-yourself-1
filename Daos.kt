package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DomainRuleDao {
    @Query("SELECT * FROM domain_rules ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DomainRuleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: DomainRuleEntity): Long

    @Update
    suspend fun update(rule: DomainRuleEntity)

    @Delete
    suspend fun delete(rule: DomainRuleEntity)

    @Query("SELECT COUNT(*) FROM domain_rules WHERE domain = :domain AND type = :type")
    suspend fun countExact(domain: String, type: String): Int

    @Query("DELETE FROM domain_rules")
    suspend fun clearAll()
}

@Dao
interface VerificationLogDao {
    @Query("SELECT * FROM verification_logs ORDER BY timestamp DESC LIMIT 100")
    fun observeRecent(): Flow<List<VerificationLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: VerificationLogEntity): Long

    @Query("DELETE FROM verification_logs")
    suspend fun clearAll()
}

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions ORDER BY startTime DESC")
    fun observeAll(): Flow<List<FocusSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: FocusSessionEntity): Long

    @Query("DELETE FROM focus_sessions")
    suspend fun clearAll()
}

@Dao
interface AppEventDao {
    @Query("SELECT * FROM app_events ORDER BY timestamp DESC LIMIT 150")
    fun observeAll(): Flow<List<AppEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: AppEventEntity): Long

    @Query("UPDATE app_events SET isRead = 1")
    suspend fun markAllRead()

    @Query("UPDATE app_events SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: Long)

    @Query("DELETE FROM app_events")
    suspend fun clearAll()
}

@Dao
interface StreakDao {
    @Query("SELECT * FROM streak_periods ORDER BY endEpochDay DESC, recordedAt DESC")
    fun observePeriods(): Flow<List<StreakPeriodEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeriod(period: StreakPeriodEntity): Long

    @Query("DELETE FROM streak_periods WHERE id = :id")
    suspend fun deletePeriod(id: Long)

    @Query("SELECT * FROM streak_check_ins ORDER BY epochDay DESC")
    fun observeCheckIns(): Flow<List<StreakCheckInEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCheckIn(checkIn: StreakCheckInEntity)

    @Query("DELETE FROM streak_check_ins WHERE epochDay = :epochDay")
    suspend fun deleteCheckIn(epochDay: Long)

    @Query("DELETE FROM streak_periods")
    suspend fun clearPeriods()

    @Query("DELETE FROM streak_check_ins")
    suspend fun clearCheckIns()
}

@Dao
interface MotivaDao {
    @Query("SELECT * FROM motiva_conversations ORDER BY updatedAt DESC")
    fun observeConversations(): Flow<List<MotivaConversationEntity>>

    @Query(
        "SELECT * FROM motiva_conversations WHERE title LIKE '%' || :query || '%' ORDER BY updatedAt DESC"
    )
    fun searchConversations(query: String): Flow<List<MotivaConversationEntity>>

    @Query("SELECT * FROM motiva_messages WHERE conversationId = :conversationId ORDER BY createdAt ASC, id ASC")
    fun observeMessages(conversationId: Long): Flow<List<MotivaMessageEntity>>

    @Query("SELECT * FROM motiva_messages WHERE conversationId = :conversationId ORDER BY createdAt ASC, id ASC")
    suspend fun getMessagesOnce(conversationId: Long): List<MotivaMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversation(conversation: MotivaConversationEntity): Long

    @Query("UPDATE motiva_conversations SET title = :title, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateConversationHeader(id: Long, title: String, updatedAt: Long)

    @Query("UPDATE motiva_conversations SET coachingMode = :mode, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateConversationMode(id: Long, mode: String, updatedAt: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MotivaMessageEntity): Long

    @Query("UPDATE motiva_messages SET content = :content WHERE id = :id")
    suspend fun updateMessageContent(id: Long, content: String)

    @Query("DELETE FROM motiva_messages WHERE id = :id")
    suspend fun deleteMessageById(id: Long)

    @Query("DELETE FROM motiva_messages WHERE conversationId = :conversationId")
    suspend fun deleteMessagesForConversation(conversationId: Long)

    @Query("DELETE FROM motiva_conversations WHERE id = :conversationId")
    suspend fun deleteConversationById(conversationId: Long)

    @Query("DELETE FROM motiva_messages")
    suspend fun clearAllMessages()

    @Query("DELETE FROM motiva_conversations")
    suspend fun clearAllConversations()
}
