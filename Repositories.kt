package com.example.data.local

import kotlinx.coroutines.flow.Flow

class DomainRuleRepository(private val dao: DomainRuleDao) {
    val rules: Flow<List<DomainRuleEntity>> = dao.observeAll()

    suspend fun exists(domain: String, type: RuleType): Boolean =
        dao.countExact(domain, type.name) > 0

    suspend fun addRule(
        domain: String,
        type: RuleType,
        note: String,
        requiresGuardianApproval: Boolean,
        isApproved: Boolean
    ): Long = dao.insert(
        DomainRuleEntity(
            domain = domain,
            type = type.name,
            note = note,
            requiresGuardianApproval = requiresGuardianApproval,
            isApproved = isApproved
        )
    )

    suspend fun approveRule(rule: DomainRuleEntity) =
        dao.update(rule.copy(isApproved = true))

    suspend fun deleteRule(rule: DomainRuleEntity) = dao.delete(rule)

    suspend fun clearAll() = dao.clearAll()
}

class VerificationLogRepository(private val dao: VerificationLogDao) {
    val logs: Flow<List<VerificationLogEntity>> = dao.observeRecent()

    suspend fun record(log: VerificationLogEntity): Long = dao.insert(log)

    suspend fun clearAll() = dao.clearAll()
}

class FocusSessionRepository(private val dao: FocusSessionDao) {
    val sessions: Flow<List<FocusSessionEntity>> = dao.observeAll()

    suspend fun record(
        startTime: Long,
        durationMinutes: Int,
        completed: Boolean,
        reflectionNote: String = ""
    ): Long = dao.insert(
        FocusSessionEntity(
            startTime = startTime,
            durationMinutes = durationMinutes,
            completed = completed,
            reflectionNote = reflectionNote
        )
    )

    suspend fun clearAll() = dao.clearAll()
}

class AppEventRepository(private val dao: AppEventDao) {
    val events: Flow<List<AppEventEntity>> = dao.observeAll()

    suspend fun logEvent(
        category: EventCategory,
        severity: EventSeverity,
        title: String,
        message: String
    ): Long = dao.insert(
        AppEventEntity(
            category = category.name,
            severity = severity.name,
            title = title,
            message = message
        )
    )

    suspend fun markAllRead() = dao.markAllRead()

    suspend fun markRead(id: Long) = dao.markRead(id)

    suspend fun clearAll() = dao.clearAll()
}

/**
 * Strictly local repository for the Personal Streak Tracker.
 * Kept isolated from guardian, event log, and notification layers.
 */
class StreakRepository(private val dao: StreakDao) {
    val periods: Flow<List<StreakPeriodEntity>> = dao.observePeriods()
    val checkIns: Flow<List<StreakCheckInEntity>> = dao.observeCheckIns()

    suspend fun recordPeriod(
        startEpochDay: Long,
        endEpochDay: Long,
        goalDays: Int,
        completedDays: Int,
        note: String = ""
    ): Long = dao.insertPeriod(
        StreakPeriodEntity(
            startEpochDay = startEpochDay,
            endEpochDay = endEpochDay,
            goalDays = goalDays,
            completedDays = completedDays.coerceAtLeast(0),
            note = note.trim()
        )
    )

    suspend fun deletePeriod(id: Long) = dao.deletePeriod(id)

    suspend fun markDayCheckedIn(epochDay: Long) =
        dao.insertCheckIn(StreakCheckInEntity(epochDay = epochDay))

    suspend fun unmarkDayCheckedIn(epochDay: Long) =
        dao.deleteCheckIn(epochDay)

    suspend fun clearAll() {
        dao.clearPeriods()
        dao.clearCheckIns()
    }
}

/**
 * Local-only repository for Motiva AI conversations and messages.
 * Never exposed to Trusted Adults or uploaded automatically.
 */
class MotivaRepository(private val dao: MotivaDao) {
    val conversations: Flow<List<MotivaConversationEntity>> = dao.observeConversations()

    fun observeMessages(conversationId: Long): Flow<List<MotivaMessageEntity>> =
        dao.observeMessages(conversationId)

    suspend fun getMessagesOnce(conversationId: Long): List<MotivaMessageEntity> =
        dao.getMessagesOnce(conversationId)

    suspend fun createConversation(title: String, coachingMode: String): Long =
        dao.insertConversation(
            MotivaConversationEntity(
                title = title.trim().ifBlank { "New Coaching Chat" }.take(60),
                coachingMode = coachingMode
            )
        )

    suspend fun updateConversationHeader(id: Long, title: String) =
        dao.updateConversationHeader(id, title.trim().take(60), System.currentTimeMillis())

    suspend fun updateConversationMode(id: Long, mode: String) =
        dao.updateConversationMode(id, mode, System.currentTimeMillis())

    suspend fun addMessage(
        conversationId: Long,
        role: String,
        content: String,
        coachingMode: String
    ): Long = dao.insertMessage(
        MotivaMessageEntity(
            conversationId = conversationId,
            role = role,
            content = content,
            coachingMode = coachingMode
        )
    )

    suspend fun updateMessageContent(id: Long, content: String) =
        dao.updateMessageContent(id, content)

    suspend fun deleteMessage(id: Long) = dao.deleteMessageById(id)

    suspend fun deleteConversation(conversationId: Long) {
        dao.deleteMessagesForConversation(conversationId)
        dao.deleteConversationById(conversationId)
    }

    suspend fun clearAll() {
        dao.clearAllMessages()
        dao.clearAllConversations()
    }
}
