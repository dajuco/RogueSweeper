package com.example.roguesweeper.presentation.screens

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.HapticFeedbackConstants
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.roguesweeper.R
import com.example.roguesweeper.data.file.MockProfileRepository
import com.example.roguesweeper.databinding.ActivityShopBinding
import com.example.roguesweeper.domain.model.PlayerProfile
import com.example.roguesweeper.domain.model.Upgrade
import com.example.roguesweeper.presentation.components.UpgradeAdapter
import com.google.android.material.snackbar.Snackbar

class ShopActivity : AppCompatActivity() {

    private lateinit var binding: ActivityShopBinding
    private lateinit var adapter: UpgradeAdapter
    private var slotId: String = "slot_1"
    private lateinit var currentProfile: PlayerProfile

    companion object {
        private const val EXTRA_SLOT_ID = "extra_slot_id"

        fun newIntent(context: Context, slotId: String): Intent {
            return Intent(context, ShopActivity::class.java).apply {
                putExtra(EXTRA_SLOT_ID, slotId)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityShopBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val density = resources.displayMetrics.density
        val padH = (20 * density).toInt()
        val padTop = (14 * density).toInt()
        val padBottom = (16 * density).toInt()

        ViewCompat.setOnApplyWindowInsetsListener(binding.shopRoot) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                systemBars.left + padH,
                systemBars.top + padTop,
                systemBars.right + padH,
                systemBars.bottom + padBottom
            )
            insets
        }

        slotId = intent.getStringExtra(EXTRA_SLOT_ID) ?: "slot_1"

        setupViews()
        loadProfileData()
    }

    private fun setupViews() {
        val slotLabel = when (slotId) {
            "slot_2" -> getString(R.string.file_2_label)
            "slot_3" -> getString(R.string.file_3_label)
            else -> getString(R.string.file_1_label)
        }
        binding.tvShopSlotIndicator.text = slotLabel

        binding.btnBackToMenu.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            finish()
        }

        adapter = UpgradeAdapter(emptyList(), 0) { upgrade ->
            processUpgradePurchase(upgrade)
        }

        binding.rvUpgrades.layoutManager = LinearLayoutManager(this)
        binding.rvUpgrades.adapter = adapter
    }

    private fun loadProfileData() {
        currentProfile = MockProfileRepository.loadProfile(slotId)
        binding.tvShopBalance.text = currentProfile.points.toString()
        adapter.updateList(currentProfile.upgrades, currentProfile.points)
    }

    private fun processUpgradePurchase(upgrade: Upgrade) {
        if (upgrade.isMaxLevel) return

        val cost = upgrade.currentCost
        if (currentProfile.points < cost) {
            binding.cardShopBalance.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            Snackbar.make(
                binding.root,
                getString(R.string.insufficient_points),
                Snackbar.LENGTH_SHORT
            ).show()
            return
        }

        val updatedPoints = currentProfile.points - cost
        val updatedUpgrades = currentProfile.upgrades.map { item ->
            if (item.id == upgrade.id) {
                item.copy(level = item.level + 1)
            } else {
                item
            }
        }

        val newShields = if (upgrade.id == "shield_capacity") {
            currentProfile.shields + 1
        } else {
            currentProfile.shields
        }

        val updatedProfile = currentProfile.copy(
            points = updatedPoints,
            shields = newShields,
            upgrades = updatedUpgrades
        )

        MockProfileRepository.saveProfile(updatedProfile)
        currentProfile = updatedProfile

        binding.tvShopBalance.text = currentProfile.points.toString()
        binding.cardShopBalance.animate()
            .scaleX(1.1f)
            .scaleY(1.1f)
            .setDuration(80)
            .withEndAction {
                binding.cardShopBalance.animate().scaleX(1f).scaleY(1f).setDuration(110).start()
            }
            .start()

        adapter.updateList(currentProfile.upgrades, currentProfile.points)

        Snackbar.make(
            binding.root,
            "${getString(R.string.upgrade_success)} (${upgrade.name} Nv.${upgrade.level + 1})",
            Snackbar.LENGTH_SHORT
        ).show()
    }
}
