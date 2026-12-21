package dev.gm05.consecutivepractices.domain

internal data class TrainerProfile(
    val fullName: String = "",
    val avatarUri: String? = null,
    val portfolioUrl: String = "",
    val reminderTime: String = "",
)
