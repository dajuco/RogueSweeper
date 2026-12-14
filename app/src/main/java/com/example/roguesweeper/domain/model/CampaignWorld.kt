package com.example.roguesweeper.domain.model

/**
 * Tipus d'estil visual per a la barra de vida del Cap.
 */
enum class BossHpBarStyle {
    MILITARY,
    APPLE_STEM,
    DRAGON_FLAME
}

/**
 * Representa els 3 mons de la campanya de RogueSweeper.
 * Cada món defineix la mida del tauler, l'ambientació i el seu Cap final (subnivell 3).
 */
enum class CampaignWorld(
    val id: String,
    val worldNumber: Int,
    val displayName: String,
    val shortName: String,
    val boardSize: BoardSize,
    val bossName: String,
    val bossHpStyle: BossHpBarStyle
) {
    MEADOW(
        id = "meadow",
        worldNumber = 1,
        displayName = "El Prat",
        shortName = "Prat",
        boardSize = BoardSize.SMALL,
        bossName = "Bomba Soldat",
        bossHpStyle = BossHpBarStyle.MILITARY
    ),
    ORCHARD(
        id = "orchard",
        worldNumber = 2,
        displayName = "El Pomerar",
        shortName = "Pomerar",
        boardSize = BoardSize.MEDIUM,
        bossName = "Bomba Poma",
        bossHpStyle = BossHpBarStyle.APPLE_STEM
    ),
    CASTLE(
        id = "castle",
        worldNumber = 3,
        displayName = "El Castell",
        shortName = "Castell",
        boardSize = BoardSize.LARGE,
        bossName = "Bomba Drac",
        bossHpStyle = BossHpBarStyle.DRAGON_FLAME
    );

    companion object {
        fun fromNumber(number: Int): CampaignWorld =
            entries.firstOrNull { it.worldNumber == number } ?: MEADOW
    }
}
