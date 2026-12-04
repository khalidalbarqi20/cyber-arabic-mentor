package com.cyberarabic.app

internal object VisionCompatibilityRules {
    fun recognizesYellow(response: String): Boolean {
        val normalized = response.lowercase()
        val mentionsYellow = normalized.contains("yellow") || normalized.contains("أصفر")
        val deniesYellow = normalized.contains("not yellow") ||
            normalized.contains("isn't yellow") ||
            normalized.contains("ليس أصفر") ||
            normalized.contains("مو أصفر")
        return mentionsYellow && !deniesYellow
    }
}
