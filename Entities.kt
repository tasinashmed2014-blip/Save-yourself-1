package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class RuleType { BLOCK, ALLOW }

enum class EventCategory { PROTECTION, TAMPER, SECURITY, WELLBEING }

enum class EventSeverity { INFO, WARN, ALERT }

@Entity(tableName = "domain_rules")
data class DomainRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val domain: String,
    val type: String, // RuleType.name
    val note: String = "",
    val requiresGuardianApproval: Boolean = false,
    val isApproved: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "verification_logs")
data class VerificationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val providerHostname: String,
    val status: String,
    val systemPrivateDnsActive: Boolean,
    val systemPrivateDnsHost: String?,
    val reachable: Boolean,
    val latencyMs: Long?,
    val summary: String
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startTime: Long,
    val durationMinutes: Int,
    val completed: Boolean,
    val reflectionNote: String = ""
)

@Entity(tableName = "app_events")
data class AppEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val category: String, // EventCategory.name
    val severity: String, // EventSeverity.name
    val title: String,
    val message: String,
    val isRead: Boolean = false
)

/**
 * Strictly local, private record of a completed or past personal streak period.
 * Never uploaded, never exposed to Trusted Adults, never sent in notifications.
 */
@Entity(tableName = "streak_periods")
data class StreakPeriodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startEpochDay: Long,
    val endEpochDay: Long,
    val goalDays: Int,
    val completedDays: Int,
    val note: String = "",
    val recordedAt: Long = System.currentTimeMillis()
)

/**
 * Strictly local daily progress check-in keyed by local calendar epoch day.
 */
@Entity(tableName = "streak_check_ins")
data class StreakCheckInEntity(
    @PrimaryKey val epochDay: Long,
    val checkedInAtMs: Long = System.currentTimeMillis()
)

/**
 * Local-only Motiva AI conversation thread. Never shared with Trusted Adults.
 */
@Entity(tableName = "motiva_conversations")
data class MotivaConversationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val coachingMode: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Local-only message inside a Motiva AI conversation thread.
 */
@Entity(tableName = "motiva_messages")
data class MotivaMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conversationId: Long,
    val role: String, // "user" or "model"
    val content: String,
    val coachingMode: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
