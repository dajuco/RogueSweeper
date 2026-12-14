package com.example.roguesweeper.presentation.screens

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.animation.OvershootInterpolator
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.roguesweeper.R
import com.example.roguesweeper.data.file.MockProfileRepository
import com.example.roguesweeper.databinding.ActivityHubBinding
import com.example.roguesweeper.domain.model.CampaignStage
import com.example.roguesweeper.domain.model.CampaignWorld
import com.example.roguesweeper.domain.model.PlayerProfile
import com.example.roguesweeper.presentation.components.StageVisualTheme
import com.google.android.material.snackbar.Snackbar
import java.util.Locale

/**
 * Pantalla 2: Campanya i Preparació (Hub) per a l'arxiu seleccionat.
 * Permet seleccionar entre els 3 Mons (Prat, Pomerar, Castell) i els seus 3 Subnivells
 * (1, 2 i 3 Cap), previsualitzant l'escena i les estadístiques abans de jugar.
 */
class HubActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHubBinding
    private val bounceInterpolator = OvershootInterpolator(2.5f)
    private var selectedSlotId: String = "slot_1"
    private var selectedStageIndex: Int = 0
    private var lastKnownHighestUnlocked: Int = -1

    companion object {
        private const val EXTRA_SLOT_ID = "extra_slot_id"

        fun newIntent(context: Context, slotId: String): Intent {
            return Intent(context, HubActivity::class.java).apply {
                putExtra(EXTRA_SLOT_ID, slotId)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityHubBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.hubRoot) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        selectedSlotId = intent.getStringExtra(EXTRA_SLOT_ID) ?: "slot_1"

        val initialProfile = MockProfileRepository.loadProfile(selectedSlotId)
        selectedStageIndex = initialProfile.highestUnlockedStage
        lastKnownHighestUnlocked = initialProfile.highestUnlockedStage

        setupNavigation()
        setupCampaignSelectors()
        setupModPanel()
        setupActionButtons()
        setupCartoonAnimations()
        refreshProfileUI()
    }

    override fun onResume() {
        super.onResume()
        val profile = MockProfileRepository.loadProfile(selectedSlotId)
        if (profile.highestUnlockedStage > lastKnownHighestUnlocked) {
            selectedStageIndex = profile.highestUnlockedStage
            lastKnownHighestUnlocked = profile.highestUnlockedStage
        }
        if (!profile.isStageUnlocked(selectedStageIndex)) {
            selectedStageIndex = profile.highestUnlockedStage
        }
        refreshProfileUI()
    }

    private fun setupNavigation() {
        binding.btnBackToFiles.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            finish()
        }
    }

    private fun setupCartoonAnimations() {
        listOf(
            binding.btnBackToFiles,
            binding.btnWorldMeadow,
            binding.btnWorldOrchard,
            binding.btnWorldCastle,
            binding.btnSublevel1,
            binding.btnSublevel2,
            binding.btnSublevel3,
            binding.btnPlayGame,
            binding.btnOpenShop
        ).forEach { attachCartoonSquish(it) }
    }

    private fun attachCartoonSquish(view: View) {
        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.animate().scaleX(0.93f).scaleY(0.93f).setDuration(60).start()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setInterpolator(bounceInterpolator)
                        .setDuration(200)
                        .start()
                }
            }
            false
        }
    }

    private fun setupCampaignSelectors() {
        binding.btnWorldMeadow.setOnClickListener { trySelectWorld(CampaignWorld.MEADOW, it) }
        binding.btnWorldOrchard.setOnClickListener { trySelectWorld(CampaignWorld.ORCHARD, it) }
        binding.btnWorldCastle.setOnClickListener { trySelectWorld(CampaignWorld.CASTLE, it) }

        binding.btnSublevel1.setOnClickListener { trySelectSublevel(1, it) }
        binding.btnSublevel2.setOnClickListener { trySelectSublevel(2, it) }
        binding.btnSublevel3.setOnClickListener { trySelectSublevel(3, it) }
    }

    private fun trySelectWorld(world: CampaignWorld, view: View) {
        val profile = MockProfileRepository.loadProfile(selectedSlotId)
        if (!profile.isWorldUnlocked(world)) {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            Snackbar.make(binding.root, getString(R.string.world_locked_msg), Snackbar.LENGTH_SHORT).show()
            return
        }

        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        val worldStages = CampaignStage.stagesForWorld(world)
        val highestInWorld = worldStages.lastOrNull { profile.isStageUnlocked(it.index) } ?: worldStages.first()
        selectedStageIndex = highestInWorld.index
        updateCampaignUI(profile)
    }

    private fun trySelectSublevel(sublevel: Int, view: View) {
        val profile = MockProfileRepository.loadProfile(selectedSlotId)
        val currentWorld = CampaignStage.byIndex(selectedStageIndex).world
        val candidate = CampaignStage.byWorldAndSublevel(currentWorld, sublevel)

        if (!profile.isStageUnlocked(candidate.index)) {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            Snackbar.make(binding.root, getString(R.string.stage_locked_msg), Snackbar.LENGTH_SHORT).show()
            return
        }

        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        selectedStageIndex = candidate.index
        updateCampaignUI(profile)
    }

    private fun setupActionButtons() {
        binding.btnPlayGame.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            val intent = GameActivity.newIntent(
                this,
                selectedSlotId,
                selectedStageIndex
            )
            startActivity(intent)
        }

        binding.btnOpenShop.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            val intent = ShopActivity.newIntent(this, selectedSlotId)
            startActivity(intent)
        }
    }

    private fun refreshProfileUI() {
        val profile: PlayerProfile = MockProfileRepository.loadProfile(selectedSlotId)
        val slotLabel = when (selectedSlotId) {
            "slot_2" -> getString(R.string.file_2_label)
            "slot_3" -> getString(R.string.file_3_label)
            else -> getString(R.string.file_1_label)
        }

        binding.tvHubSlotBadge.text = slotLabel.uppercase(Locale.getDefault())
        binding.tvHubPoints.text = profile.points.toString()

        val affordableCount = profile.upgrades.count { !it.isMaxLevel && profile.points >= it.currentCost }
        if (affordableCount > 0) {
            binding.tvShopAffordableBadge.visibility = View.VISIBLE
            binding.tvShopAffordableBadge.text = "+$affordableCount"
        } else {
            binding.tvShopAffordableBadge.visibility = View.GONE
        }

        updateCampaignUI(profile)
    }

    private fun updateCampaignUI(profile: PlayerProfile) {
        val stage = CampaignStage.byIndex(selectedStageIndex)
        val theme = StageVisualTheme.forStage(this, stage)
        val world = stage.world

        // Progress badge
        binding.tvCampaignProgressBadge.text =
            "SUPERAT ${profile.completedStages.size}/${CampaignStage.TOTAL_STAGES}"

        // World buttons text & lock states
        val orchardUnlocked = profile.isWorldUnlocked(CampaignWorld.ORCHARD)
        val castleUnlocked = profile.isWorldUnlocked(CampaignWorld.CASTLE)

        binding.btnWorldMeadow.text = "🌿 Prat\n8×8"
        binding.btnWorldOrchard.text = if (orchardUnlocked) "🍎 Pomerar\n10×10" else "🍎 Pomerar 🔒\n10×10"
        binding.btnWorldCastle.text = if (castleUnlocked) "🏰 Castell\n12×12" else "🏰 Castell 🔒\n12×12"

        binding.btnWorldMeadow.isSelected = (world == CampaignWorld.MEADOW)
        binding.btnWorldOrchard.isSelected = (world == CampaignWorld.ORCHARD)
        binding.btnWorldCastle.isSelected = (world == CampaignWorld.CASTLE)

        binding.btnWorldOrchard.alpha = if (orchardUnlocked) 1.0f else 0.55f
        binding.btnWorldCastle.alpha = if (castleUnlocked) 1.0f else 0.55f

        // Sublevel buttons for the selected world
        val s1 = CampaignStage.byWorldAndSublevel(world, 1)
        val s2 = CampaignStage.byWorldAndSublevel(world, 2)
        val s3 = CampaignStage.byWorldAndSublevel(world, 3)

        binding.btnSublevel1.text = formatSublevelChip(profile, s1, "1 • Fàcil")
        binding.btnSublevel2.text = formatSublevelChip(profile, s2, "2 • Mitjà")
        binding.btnSublevel3.text = formatSublevelChip(profile, s3, "3 • 💀 CAP")

        binding.btnSublevel1.isSelected = (stage.sublevel == 1)
        binding.btnSublevel2.isSelected = (stage.sublevel == 2)
        binding.btnSublevel3.isSelected = (stage.sublevel == 3)

        binding.btnSublevel1.alpha = if (profile.isStageUnlocked(s1.index)) 1.0f else 0.55f
        binding.btnSublevel2.alpha = if (profile.isStageUnlocked(s2.index)) 1.0f else 0.55f
        binding.btnSublevel3.alpha = if (profile.isStageUnlocked(s3.index)) 1.0f else 0.55f

        // Scene & Boss Preview Card
        binding.ivStageScenePreview.setImageResource(theme.sceneBgRes)
        binding.tvStageCodeBadge.text = "FASE ${stage.code}"
        binding.tvStageSceneTitle.text = stage.sceneTitle
        binding.tvStageBonusLabel.text = "BONUS +${stage.victoryBaseBonus}"

        if (stage.isBoss) {
            binding.tvStageBossBadge.visibility = View.VISIBLE
            binding.ivStageBossPreview.visibility = View.VISIBLE
            binding.ivStageBossPreview.setImageResource(theme.bossDrawableRes)
            binding.tvStageSceneSubtitle.text =
                "${world.displayName} (${stage.boardSize.label}) • Cap: ${stage.bossName}"
            binding.tvBtnPlayStageLabel.text = "DESAFIAR CAP (${stage.code})"
        } else {
            binding.tvStageBossBadge.visibility = View.GONE
            binding.ivStageBossPreview.visibility = View.GONE
            binding.tvStageSceneSubtitle.text =
                "${world.displayName} (${stage.boardSize.label}) • ${stage.difficulty.displayName}"
            binding.tvBtnPlayStageLabel.text = "JUGAR FASE ${stage.code}"
        }

        updateRunSummary(profile, stage)
    }

    private fun formatSublevelChip(profile: PlayerProfile, stage: CampaignStage, label: String): String {
        val statusIcon = when {
            profile.isStageCompleted(stage.index) -> " ✓"
            !profile.isStageUnlocked(stage.index) -> " 🔒"
            else -> ""
        }
        return "$label$statusIcon\n${stage.multiplierText}"
    }

    private fun updateRunSummary(profile: PlayerProfile, stage: CampaignStage) {
        val effectiveMultiplier = stage.lootMultiplier * profile.mineValueBonus
        val formattedMult = if (effectiveMultiplier % 1f == 0f) {
            "x${effectiveMultiplier.toInt()}.0"
        } else {
            val clean = String.format(Locale.US, "%.2f", effectiveMultiplier).trimEnd('0')
            "x$clean"
        }

        binding.tvSummaryLives.text = profile.maxLives.toString()
        binding.tvSummaryShields.text = profile.maxShields.toString()
        binding.tvSummaryMultiplier.text = formattedMult

        if (profile.radarCharges > 0) {
            binding.tvSummaryMinesLabel.text = "MINES • RADAR"
            binding.tvSummaryMines.text = "${stage.totalMines} • 📡${profile.radarCharges}"
        } else {
            binding.tvSummaryMinesLabel.text = getString(R.string.hud_mines)
            binding.tvSummaryMines.text = stage.totalMines.toString()
        }
    }

    private fun setupModPanel() {
        binding.cardModPanel.visibility = View.GONE

        binding.tvHubSlotBadge.setOnClickListener {
            val willBeVisible = (binding.cardModPanel.visibility != View.VISIBLE)
            binding.cardModPanel.visibility = if (willBeVisible) View.VISIBLE else View.GONE
            val msg = if (willBeVisible) "🛠️ Mod Panel obert" else "🛠️ Mod Panel amagat"
            Snackbar.make(binding.root, msg, Snackbar.LENGTH_SHORT).show()
        }

        binding.btnToggleModPanel.setOnClickListener {
            binding.cardModPanel.visibility = View.GONE
        }

        binding.btnModAdd500.setOnClickListener { modifyPoints(500) }
        binding.btnModAdd2000.setOnClickListener { modifyPoints(2000) }
        binding.btnModAdd10000.setOnClickListener { modifyPoints(10000) }

        binding.btnModSub500.setOnClickListener { modifyPoints(-500) }
        binding.btnModSub2000.setOnClickListener { modifyPoints(-2000) }
        binding.btnModSetZero.setOnClickListener { setPoints(0) }

        binding.btnModUnlockAllStages.setOnClickListener {
            val profile = MockProfileRepository.loadProfile(selectedSlotId)
            val unlockedProfile = profile.copy(
                highestUnlockedStage = CampaignStage.MAX_STAGE_INDEX
            )
            MockProfileRepository.saveProfile(unlockedProfile)
            lastKnownHighestUnlocked = CampaignStage.MAX_STAGE_INDEX
            refreshProfileUI()
            Snackbar.make(binding.root, "🔓 Totes les fases (1-1 a 3-3) desbloquejades!", Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun modifyPoints(delta: Int) {
        val profile = MockProfileRepository.loadProfile(selectedSlotId)
        val newPoints = (profile.points + delta).coerceAtLeast(0)
        MockProfileRepository.saveProfile(profile.copy(points = newPoints))
        refreshProfileUI()

        val sign = if (delta >= 0) "+$delta" else "$delta"
        Snackbar.make(binding.root, "🪙 Saldo modificat ($sign pts) • Total: $newPoints", Snackbar.LENGTH_SHORT).show()
    }

    private fun setPoints(amount: Int) {
        val profile = MockProfileRepository.loadProfile(selectedSlotId)
        MockProfileRepository.saveProfile(profile.copy(points = amount.coerceAtLeast(0)))
        refreshProfileUI()

        Snackbar.make(binding.root, "🪙 Saldo restablert a $amount pts", Snackbar.LENGTH_SHORT).show()
    }
}
