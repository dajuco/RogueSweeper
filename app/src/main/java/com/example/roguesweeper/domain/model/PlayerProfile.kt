package com.example.roguesweeper.domain.model

/**
 * Representa el perfil guardat d'un jugador (saldo, progrés de campanya i millores adquirides).
 */
data class PlayerProfile(
    val slotId: String,
    val points: Int = 0,
    val shields: Int = 0,
    val highestUnlockedStage: Int = 0,
    val completedStages: Set<Int> = emptySet(),
    val upgrades: List<Upgrade> = defaultUpgrades()
) {
    fun upgradeLevel(id: String): Int = upgrades.find { it.id == id }?.level ?: 0

    val maxShields: Int
        get() = maxOf(shields, upgradeLevel("shield_capacity"))

    val maxLives: Int
        get() = 1 + upgradeLevel("extra_lives")

    val radarCharges: Int
        get() = upgradeLevel("radar")

    val mineValueBonus: Int
        get() = 1 + upgradeLevel("mine_value")

    val initialRevealLevel: Int
        get() = upgradeLevel("initial_reveal")

    fun isStageUnlocked(stageIndex: Int): Boolean = stageIndex <= highestUnlockedStage

    fun isStageCompleted(stageIndex: Int): Boolean = completedStages.contains(stageIndex)

    fun isWorldUnlocked(world: CampaignWorld): Boolean {
        val firstStageOfWorld = (world.worldNumber - 1) * 3
        return firstStageOfWorld <= highestUnlockedStage
    }

    val completionPercent: Int
        get() {
            val totalUpgradeLevels = upgrades.sumOf { it.level }
            val maxUpgradeLevels = upgrades.sumOf { it.maxLevel }
            val currentSteps = completedStages.size + totalUpgradeLevels
            val totalSteps = (CampaignStage.TOTAL_STAGES + maxUpgradeLevels).coerceAtLeast(1)
            return ((currentSteps * 100f) / totalSteps).toInt().coerceIn(0, 100)
        }

    fun withStageCompleted(stageIndex: Int, earnedPoints: Int): PlayerProfile {
        val validStage = stageIndex.coerceIn(0, CampaignStage.MAX_STAGE_INDEX)
        val nextUnlocked = (validStage + 1).coerceAtMost(CampaignStage.MAX_STAGE_INDEX)
        return copy(
            points = (points + earnedPoints).coerceAtLeast(0),
            highestUnlockedStage = maxOf(highestUnlockedStage, nextUnlocked),
            completedStages = completedStages + validStage
        )
    }

    companion object {
        fun defaultUpgrades(): List<Upgrade> = listOf(
            Upgrade(
                id = "shield_capacity",
                name = "Capacitat d'Escuts",
                description = "Permet sobreviure a detonacions accidentals per partida.",
                level = 0,
                maxLevel = 3,
                baseCost = 100
            ),
            Upgrade(
                id = "initial_reveal",
                name = "Revelació Inicial",
                description = "Comença cada partida amb una zona segura ja revelada.",
                level = 0,
                maxLevel = 3,
                baseCost = 150
            ),
            Upgrade(
                id = "mine_value",
                name = "Valor de Mina",
                description = "Augmenta els punts obtinguts per cada casella segura descoberta.",
                level = 0,
                maxLevel = 5,
                baseCost = 75
            ),
            Upgrade(
                id = "radar",
                name = "Radar de Mines",
                description = "Afegeix usos del botó Radar per detectar i marcar una mina oculta.",
                level = 0,
                maxLevel = 3,
                baseCost = 200
            ),
            Upgrade(
                id = "extra_lives",
                name = "Vides Extra",
                description = "Afegeix vides permanents per sobreviure a una explosió sense escuts.",
                level = 0,
                maxLevel = 2,
                baseCost = 450
            )
        )

        fun createDefault(slotId: String): PlayerProfile = PlayerProfile(
            slotId = slotId,
            points = 0,
            shields = 0,
            highestUnlockedStage = 0,
            completedStages = emptySet(),
            upgrades = defaultUpgrades()
        )
    }
}
