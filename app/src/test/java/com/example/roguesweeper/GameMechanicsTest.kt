package com.example.roguesweeper

import com.example.roguesweeper.data.file.MockProfileRepository
import com.example.roguesweeper.domain.model.BoardSize
import com.example.roguesweeper.domain.model.BossHpBarStyle
import com.example.roguesweeper.domain.model.CampaignStage
import com.example.roguesweeper.domain.model.CampaignWorld
import com.example.roguesweeper.domain.model.Cell
import com.example.roguesweeper.domain.model.GameDifficulty
import com.example.roguesweeper.domain.model.PlayerProfile
import com.example.roguesweeper.domain.model.Upgrade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameMechanicsTest {

    @Test
    fun testBoardSizeDimensions() {
        assertEquals(8, BoardSize.SMALL.rows)
        assertEquals(8, BoardSize.SMALL.cols)

        assertEquals(10, BoardSize.MEDIUM.rows)
        assertEquals(10, BoardSize.MEDIUM.cols)

        assertEquals(12, BoardSize.LARGE.rows)
        assertEquals(12, BoardSize.LARGE.cols)

        assertEquals(BoardSize.SMALL, BoardSize.fromId("unknown"))
        assertEquals(BoardSize.MEDIUM, BoardSize.fromId("medium"))
    }

    @Test
    fun testGameDifficultyMultipliersAndMines() {
        assertEquals(1.0f, GameDifficulty.EASY.multiplier, 0.001f)
        assertEquals(1.25f, GameDifficulty.MEDIUM.multiplier, 0.001f)
        assertEquals(1.5f, GameDifficulty.HARD.multiplier, 0.001f)

        assertEquals(10, GameDifficulty.EASY.calculateMines(BoardSize.SMALL))
        assertEquals(14, GameDifficulty.MEDIUM.calculateMines(BoardSize.SMALL))
        assertEquals(18, GameDifficulty.HARD.calculateMines(BoardSize.SMALL))

        assertEquals(15, GameDifficulty.EASY.calculateMines(BoardSize.MEDIUM))
        assertEquals(22, GameDifficulty.MEDIUM.calculateMines(BoardSize.MEDIUM))
        assertEquals(28, GameDifficulty.HARD.calculateMines(BoardSize.MEDIUM))

        assertEquals(22, GameDifficulty.EASY.calculateMines(BoardSize.LARGE))
        assertEquals(32, GameDifficulty.MEDIUM.calculateMines(BoardSize.LARGE))
        assertEquals(40, GameDifficulty.HARD.calculateMines(BoardSize.LARGE))
    }

    @Test
    fun testCampaignWorldsStagesAndBosses() {
        assertEquals(9, CampaignStage.ALL.size)

        // World 1: Prat (8x8) -> Boss: Bomba Soldat
        val s11 = CampaignStage.byIndex(0)
        val s13 = CampaignStage.byIndex(2)
        assertEquals("1-1", s11.code)
        assertEquals(BoardSize.SMALL, s11.boardSize)
        assertFalse(s11.isBoss)
        assertNull(s11.bossName)

        assertEquals("1-3", s13.code)
        assertTrue(s13.isBoss)
        assertEquals("Bomba Soldat", s13.bossName)
        assertEquals(BossHpBarStyle.MILITARY, s13.world.bossHpStyle)

        // World 2: Pomerar (10x10) -> Boss: Bomba Poma with Apple Stem HP bar
        val s23 = CampaignStage.byIndex(5)
        assertEquals("2-3", s23.code)
        assertEquals(BoardSize.MEDIUM, s23.boardSize)
        assertTrue(s23.isBoss)
        assertEquals("Bomba Poma", s23.bossName)
        assertEquals(BossHpBarStyle.APPLE_STEM, s23.world.bossHpStyle)

        // World 3: Castell (12x12) -> Progressive scenes & Final Boss: Bomba Drac
        val s31 = CampaignStage.byIndex(6)
        val s32 = CampaignStage.byIndex(7)
        val s33 = CampaignStage.byIndex(8)
        assertEquals("Pont d'Entrada", s31.sceneTitle)
        assertEquals("Sala Principal", s32.sceneTitle)
        assertEquals("Tron del Rei", s33.sceneTitle)
        assertEquals(BoardSize.LARGE, s33.boardSize)
        assertTrue(s33.isBoss)
        assertEquals("Bomba Drac", s33.bossName)
    }

    @Test
    fun testProfileShopUpgradesReplacedWithRadarAndExtraLives() {
        val defaultProfile = PlayerProfile.createDefault("test_slot")

        assertNull("Board size upgrade removed from shop", defaultProfile.upgrades.find { it.id == "board_size" })
        assertNull("Difficulty upgrade removed from shop", defaultProfile.upgrades.find { it.id == "difficulty_tier" })

        val radarUpgrade = defaultProfile.upgrades.find { it.id == "radar" }
        val livesUpgrade = defaultProfile.upgrades.find { it.id == "extra_lives" }
        val shieldUpgrade = defaultProfile.upgrades.find { it.id == "shield_capacity" }

        assertNotNull("Radar upgrade must exist", radarUpgrade)
        assertNotNull("Extra lives upgrade must exist", livesUpgrade)
        assertNotNull("Shield upgrade must exist", shieldUpgrade)

        assertTrue(
            "Extra lives should be more expensive than basic upgrades",
            livesUpgrade!!.baseCost > radarUpgrade!!.baseCost && livesUpgrade.baseCost > shieldUpgrade!!.baseCost
        )

        assertEquals(1, defaultProfile.maxLives)
        assertEquals(0, defaultProfile.radarCharges)
        assertEquals(0, defaultProfile.highestUnlockedStage)
    }

    @Test
    fun testPermanentCampaignUnlockingAndLivesCalculation() {
        var profile = PlayerProfile.createDefault("campaign_slot")
        assertTrue(profile.isWorldUnlocked(CampaignWorld.MEADOW))
        assertFalse(profile.isWorldUnlocked(CampaignWorld.ORCHARD))
        assertFalse(profile.isWorldUnlocked(CampaignWorld.CASTLE))

        // Beat 1-1, 1-2, and 1-3 (Boss) -> unlocks World 2 (2-1, index 3)!
        profile = profile.withStageCompleted(0, 120)
        assertEquals(1, profile.highestUnlockedStage)
        profile = profile.withStageCompleted(1, 160)
        assertEquals(2, profile.highestUnlockedStage)
        profile = profile.withStageCompleted(2, 350)
        assertEquals(3, profile.highestUnlockedStage)
        assertTrue(profile.isWorldUnlocked(CampaignWorld.ORCHARD))
        assertEquals(setOf(0, 1, 2), profile.completedStages)
        assertEquals(630, profile.points)
    }

    @Test
    fun testMockProfileRepositorySanitizesLegacyUpgradesAndPreservesValidOnes() {
        val legacyProfile = PlayerProfile(
            slotId = "slot_1",
            points = 500,
            shields = 0,
            highestUnlockedStage = 2,
            completedStages = setOf(0, 1),
            upgrades = listOf(
                Upgrade("board_size", "Legacy", "", 2, 2, 250),
                Upgrade("extra_lives", "Vides Extra", "", 2, 2, 450),
                Upgrade("radar", "Radar", "", 1, 3, 200)
            )
        )
        MockProfileRepository.saveProfile(legacyProfile)
        val loaded = MockProfileRepository.loadProfile("slot_1")

        assertNull(loaded.upgrades.find { it.id == "board_size" })
        assertEquals(3, loaded.maxLives) // 1 base + 2 extra_lives
        assertEquals(1, loaded.radarCharges)
        assertEquals(2, loaded.highestUnlockedStage)
        assertEquals(setOf(0, 1), loaded.completedStages)

        MockProfileRepository.resetProfile("slot_1")
    }

    @Test
    fun testChordingConditionEvaluation() {
        val board = Array(3) { r ->
            Array(3) { c ->
                Cell(row = r, col = c)
            }
        }
        board[1][1] = board[1][1].copy(isRevealed = true, adjacentMines = 1)
        board[0][0] = board[0][0].copy(isFlagged = true)

        var flaggedCount = 0
        for (dr in -1..1) {
            for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val nr = 1 + dr
                val nc = 1 + dc
                if (board[nr][nc].isFlagged) flaggedCount++
            }
        }

        assertEquals(board[1][1].adjacentMines, flaggedCount)

        val neighborsToReveal = mutableListOf<Pair<Int, Int>>()
        for (dr in -1..1) {
            for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val nr = 1 + dr
                val nc = 1 + dc
                val cell = board[nr][nc]
                if (!cell.isRevealed && !cell.isFlagged) {
                    neighborsToReveal.add(nr to nc)
                }
            }
        }

        assertEquals(7, neighborsToReveal.size)
    }

    @Test
    fun testModPanelPointsModification() {
        val initialProfile = PlayerProfile.createDefault("mod_test")
        assertEquals(0, initialProfile.points)

        val addedProfile = initialProfile.copy(points = initialProfile.points + 2000)
        assertEquals(2000, addedProfile.points)

        val subtractedProfile = addedProfile.copy(points = (addedProfile.points - 3000).coerceAtLeast(0))
        assertEquals(0, subtractedProfile.points)
    }
}
