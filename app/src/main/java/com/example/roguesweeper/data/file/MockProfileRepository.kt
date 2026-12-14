package com.example.roguesweeper.data.file

import android.content.Context
import com.example.roguesweeper.domain.model.CampaignStage
import com.example.roguesweeper.domain.model.PlayerProfile
import com.example.roguesweeper.domain.repository.IProfileRepository
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Repositori de perfils amb persistència permanent en JSON local (filesDir).
 * Manté el progrés de les ranures (slot_1, slot_2, slot_3) entre reinicis de l'app.
 */
object MockProfileRepository : IProfileRepository {

    private const val STORAGE_FILE_NAME = "roguesweeper_profiles.json"

    private var storageFile: File? = null

    private val profiles = mutableMapOf<String, PlayerProfile>(
        "slot_1" to PlayerProfile.createDefault("slot_1"),
        "slot_2" to PlayerProfile.createDefault("slot_2"),
        "slot_3" to PlayerProfile.createDefault("slot_3")
    )

    @Synchronized
    fun init(context: Context) {
        storageFile = File(context.applicationContext.filesDir, STORAGE_FILE_NAME)
        loadFromDisk()
    }

    @Synchronized
    override fun loadProfile(slotId: String): PlayerProfile {
        val raw = profiles.getOrPut(slotId) { PlayerProfile.createDefault(slotId) }
        val sanitized = sanitizeProfile(raw)
        profiles[slotId] = sanitized
        return sanitized
    }

    @Synchronized
    override fun saveProfile(profile: PlayerProfile) {
        profiles[profile.slotId] = sanitizeProfile(profile)
        saveToDisk()
    }

    @Synchronized
    override fun resetProfile(slotId: String): PlayerProfile {
        val defaultProfile = PlayerProfile.createDefault(slotId)
        profiles[slotId] = defaultProfile
        saveToDisk()
        return defaultProfile
    }

    @Synchronized
    override fun exportToCsv(slotId: String): String {
        val profile = loadProfile(slotId)
        return "slotId,points,shields,lives,highestStage,completedStages\n" +
            "${profile.slotId},${profile.points},${profile.maxShields},${profile.maxLives}," +
            "${profile.highestUnlockedStage},${profile.completedStages.size}"
    }

    private fun sanitizeProfile(profile: PlayerProfile): PlayerProfile {
        val levelById = profile.upgrades.associate { it.id to it.level }
        val sanitizedUpgrades = PlayerProfile.defaultUpgrades().map { defaultUpgrade ->
            val savedLevel = levelById[defaultUpgrade.id] ?: defaultUpgrade.level
            defaultUpgrade.copy(level = savedLevel.coerceIn(0, defaultUpgrade.maxLevel))
        }
        val shieldUpgradeLevel = sanitizedUpgrades.find { it.id == "shield_capacity" }?.level ?: 0
        val sanitizedCompleted = profile.completedStages
            .filter { it in 0..CampaignStage.MAX_STAGE_INDEX }
            .toSet()
        val minUnlockedFromCompleted = if (sanitizedCompleted.isEmpty()) {
            0
        } else {
            (sanitizedCompleted.max() + 1).coerceAtMost(CampaignStage.MAX_STAGE_INDEX)
        }
        val sanitizedHighest = maxOf(profile.highestUnlockedStage, minUnlockedFromCompleted)
            .coerceIn(0, CampaignStage.MAX_STAGE_INDEX)

        return profile.copy(
            points = profile.points.coerceAtLeast(0),
            shields = maxOf(profile.shields, shieldUpgradeLevel).coerceAtLeast(0),
            highestUnlockedStage = sanitizedHighest,
            completedStages = sanitizedCompleted,
            upgrades = sanitizedUpgrades
        )
    }

    private fun loadFromDisk() {
        val file = storageFile ?: return
        if (!file.exists()) return
        try {
            val text = file.readText()
            if (text.isBlank()) return
            val root = JSONObject(text)
            val keys = root.keys()
            while (keys.hasNext()) {
                val slotId = keys.next()
                val obj = root.optJSONObject(slotId) ?: continue
                val points = obj.optInt("points", 0)
                val shields = obj.optInt("shields", 0)
                val highestUnlocked = obj.optInt("highestUnlockedStage", 0)

                val completedSet = mutableSetOf<Int>()
                val completedArr = obj.optJSONArray("completedStages")
                if (completedArr != null) {
                    for (i in 0 until completedArr.length()) {
                        val idx = completedArr.optInt(i, -1)
                        if (idx in 0..CampaignStage.MAX_STAGE_INDEX) {
                            completedSet.add(idx)
                        }
                    }
                }

                val upgradesArr = obj.optJSONArray("upgrades") ?: JSONArray()
                val savedLevels = mutableMapOf<String, Int>()
                for (i in 0 until upgradesArr.length()) {
                    val uObj = upgradesArr.optJSONObject(i) ?: continue
                    val id = uObj.optString("id", "")
                    if (id.isNotEmpty()) {
                        savedLevels[id] = uObj.optInt("level", 0)
                    }
                }
                val mergedUpgrades = PlayerProfile.defaultUpgrades().map { def ->
                    val lvl = (savedLevels[def.id] ?: 0).coerceIn(0, def.maxLevel)
                    def.copy(level = lvl)
                }
                profiles[slotId] = sanitizeProfile(
                    PlayerProfile(
                        slotId = slotId,
                        points = points.coerceAtLeast(0),
                        shields = shields.coerceAtLeast(0),
                        highestUnlockedStage = highestUnlocked,
                        completedStages = completedSet,
                        upgrades = mergedUpgrades
                    )
                )
            }
        } catch (_: Exception) {
            // Si el fitxer està corrupte, conservem els valors per defecte a 0
        }
    }

    private fun saveToDisk() {
        val file = storageFile ?: return
        try {
            val root = JSONObject()
            for ((slotId, profile) in profiles) {
                val obj = JSONObject()
                obj.put("points", profile.points)
                obj.put("shields", profile.maxShields)
                obj.put("highestUnlockedStage", profile.highestUnlockedStage)

                val completedArr = JSONArray()
                for (stageIdx in profile.completedStages.sorted()) {
                    completedArr.put(stageIdx)
                }
                obj.put("completedStages", completedArr)

                val upgradesArr = JSONArray()
                for (upgrade in profile.upgrades) {
                    val uObj = JSONObject()
                    uObj.put("id", upgrade.id)
                    uObj.put("level", upgrade.level)
                    upgradesArr.put(uObj)
                }
                obj.put("upgrades", upgradesArr)
                root.put(slotId, obj)
            }
            val tmpFile = File(file.parentFile, "$STORAGE_FILE_NAME.tmp")
            tmpFile.writeText(root.toString())
            if (!tmpFile.renameTo(file)) {
                file.writeText(root.toString())
                tmpFile.delete()
            }
        } catch (_: Exception) {
            // Ignora errors d'E/S puntuals per no tancar l'app
        }
    }
}
