package com.example.roguesweeper.domain.model

/**
 * Representa els nivells de dificultat del joc, amb major densitat de mines
 * i multiplicador proporcional de guanys de botí.
 */
enum class GameDifficulty(
    val id: String,
    val displayName: String,
    val multiplier: Float,
    val multiplierText: String,
    val requiredLevel: Int
) {
    EASY("easy", "Fàcil", 1.0f, "1.0x", 0),
    MEDIUM("medium", "Mitjà", 1.25f, "1.25x", 1),
    HARD("hard", "Difícil", 1.5f, "1.5x", 2);

    fun calculateMines(size: BoardSize): Int {
        return when (this) {
            EASY -> when (size) {
                BoardSize.SMALL -> 10     // 8x8: 10 mines (~15.6%)
                BoardSize.MEDIUM -> 15    // 10x10: 15 mines (15.0%)
                BoardSize.LARGE -> 22     // 12x12: 22 mines (~15.3%)
            }
            MEDIUM -> when (size) {
                BoardSize.SMALL -> 14     // 8x8: 14 mines (~21.8%)
                BoardSize.MEDIUM -> 22    // 10x10: 22 mines (22.0%)
                BoardSize.LARGE -> 32     // 12x12: 32 mines (~22.2%)
            }
            HARD -> when (size) {
                BoardSize.SMALL -> 18     // 8x8: 18 mines (~28.1%)
                BoardSize.MEDIUM -> 28    // 10x10: 28 mines (28.0%)
                BoardSize.LARGE -> 40     // 12x12: 40 mines (~27.8%)
            }
        }
    }

    companion object {
        fun fromId(id: String?): GameDifficulty = entries.firstOrNull { it.id == id } ?: EASY
    }
}
