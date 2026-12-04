package com.cyberarabic.app

/** Keeps the in-memory and persisted assistant transcript bounded consistently. */
internal object AssistantHistoryLimits {
    const val MAX_STORED_MESSAGES = 100

    fun <T> retainRecent(messages: List<T>): List<T> =
        messages.takeLast(MAX_STORED_MESSAGES)
}
