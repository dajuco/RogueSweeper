package com.example.roguesweeper.domain.model

/**
 * Representa les opcions de dimensions per al tauler de joc.
 */
enum class BoardSize(
    val id: String,
    val label: String,
    val rows: Int,
    val cols: Int,
    val requiredLevel: Int
) {
    SMALL("small", "8x8", 8, 8, 0),
    MEDIUM("medium", "10x10", 10, 10, 1),
    LARGE("large", "12x12", 12, 12, 2);

    companion object {
        fun fromId(id: String?): BoardSize = entries.firstOrNull { it.id == id } ?: SMALL
    }
}
