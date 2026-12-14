package com.example.roguesweeper.domain.model

import java.util.Locale

/**
 * Representa cadascuna de les 9 fases de la campanya (3 Mons x 3 Subnivells).
 */
data class CampaignStage(
    val index: Int,
    val world: CampaignWorld,
    val sublevel: Int,
    val sceneTitle: String,
    val difficulty: GameDifficulty,
    val lootMultiplier: Float,
    val victoryBaseBonus: Int
) {
    val code: String
        get() = "${world.worldNumber}-$sublevel"

    val boardSize: BoardSize
        get() = world.boardSize

    val totalMines: Int
        get() = difficulty.calculateMines(boardSize)

    val isBoss: Boolean
        get() = sublevel == 3

    val bossName: String?
        get() = if (isBoss) world.bossName else null

    val multiplierText: String
        get() = if (lootMultiplier % 1f == 0f) {
            String.format(Locale.US, "%.1fx", lootMultiplier)
        } else {
            val formatted = String.format(Locale.US, "%.2f", lootMultiplier).trimEnd('0')
            "${formatted}x"
        }

    companion object {
        const val TOTAL_STAGES = 9
        const val MAX_STAGE_INDEX = TOTAL_STAGES - 1

        val ALL: List<CampaignStage> = listOf(
            // MÓN 1: EL PRAT (8x8)
            CampaignStage(
                index = 0,
                world = CampaignWorld.MEADOW,
                sublevel = 1,
                sceneTitle = "Entrada del Prat",
                difficulty = GameDifficulty.EASY,
                lootMultiplier = 1.0f,
                victoryBaseBonus = 100
            ),
            CampaignStage(
                index = 1,
                world = CampaignWorld.MEADOW,
                sublevel = 2,
                sceneTitle = "Camí del Campament",
                difficulty = GameDifficulty.MEDIUM,
                lootMultiplier = 1.25f,
                victoryBaseBonus = 140
            ),
            CampaignStage(
                index = 2,
                world = CampaignWorld.MEADOW,
                sublevel = 3,
                sceneTitle = "Trinxera del Prat",
                difficulty = GameDifficulty.HARD,
                lootMultiplier = 1.6f,
                victoryBaseBonus = 250
            ),

            // MÓN 2: EL POMERAR (10x10)
            CampaignStage(
                index = 3,
                world = CampaignWorld.ORCHARD,
                sublevel = 1,
                sceneTitle = "Vora del Pomerar",
                difficulty = GameDifficulty.EASY,
                lootMultiplier = 1.3f,
                victoryBaseBonus = 180
            ),
            CampaignStage(
                index = 4,
                world = CampaignWorld.ORCHARD,
                sublevel = 2,
                sceneTitle = "Camí de Pomes",
                difficulty = GameDifficulty.MEDIUM,
                lootMultiplier = 1.6f,
                victoryBaseBonus = 240
            ),
            CampaignStage(
                index = 5,
                world = CampaignWorld.ORCHARD,
                sublevel = 3,
                sceneTitle = "El Gran Pomer",
                difficulty = GameDifficulty.HARD,
                lootMultiplier = 2.0f,
                victoryBaseBonus = 400
            ),

            // MÓN 3: EL CASTELL (12x12)
            CampaignStage(
                index = 6,
                world = CampaignWorld.CASTLE,
                sublevel = 1,
                sceneTitle = "Pont d'Entrada",
                difficulty = GameDifficulty.EASY,
                lootMultiplier = 1.75f,
                victoryBaseBonus = 280
            ),
            CampaignStage(
                index = 7,
                world = CampaignWorld.CASTLE,
                sublevel = 2,
                sceneTitle = "Sala Principal",
                difficulty = GameDifficulty.MEDIUM,
                lootMultiplier = 2.1f,
                victoryBaseBonus = 380
            ),
            CampaignStage(
                index = 8,
                world = CampaignWorld.CASTLE,
                sublevel = 3,
                sceneTitle = "Tron del Rei",
                difficulty = GameDifficulty.HARD,
                lootMultiplier = 2.6f,
                victoryBaseBonus = 650
            )
        )

        fun byIndex(index: Int): CampaignStage =
            ALL.getOrNull(index.coerceIn(0, MAX_STAGE_INDEX)) ?: ALL.first()

        fun byWorldAndSublevel(world: CampaignWorld, sublevel: Int): CampaignStage =
            ALL.firstOrNull { it.world == world && it.sublevel == sublevel } ?: ALL.first()

        fun stagesForWorld(world: CampaignWorld): List<CampaignStage> =
            ALL.filter { it.world == world }
    }
}
