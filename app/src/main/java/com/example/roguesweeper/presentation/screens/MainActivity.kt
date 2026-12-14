package com.example.roguesweeper.presentation.screens

import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.animation.OvershootInterpolator
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.roguesweeper.R
import com.example.roguesweeper.data.file.MockProfileRepository
import com.example.roguesweeper.databinding.ActivityMainBinding
import com.example.roguesweeper.domain.model.PlayerProfile
import com.google.android.material.snackbar.Snackbar

/**
 * Pantalla 1: Selector d'Arxius (estil The Binding of Isaac + estètica cartoon Grindstone).
 * Tocar un arxiu obre la pantalla de resum (HubActivity) d'aquella ranura.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val bounceInterpolator = OvershootInterpolator(2.4f)
    private var isDeleteMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val density = resources.displayMetrics.density
        val padH = (18 * density).toInt()
        val padV = (24 * density).toInt()

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                systemBars.left + padH,
                systemBars.top + padV,
                systemBars.right + padH,
                systemBars.bottom + padV
            )
            insets
        }

        setupFileCards()
        setupDeleteButton()
        refreshFilePosters()
    }

    override fun onResume() {
        super.onResume()
        refreshFilePosters()
    }

    private fun setupFileCards() {
        attachCartoonSquish(binding.cardFile1)
        attachCartoonSquish(binding.cardFile2)
        attachCartoonSquish(binding.cardFile3)
        attachCartoonSquish(binding.btnDeleteFileMode)

        binding.cardFile1.setOnClickListener { handleFileSelected("slot_1", getString(R.string.file_1_label), it) }
        binding.cardFile2.setOnClickListener { handleFileSelected("slot_2", getString(R.string.file_2_label), it) }
        binding.cardFile3.setOnClickListener { handleFileSelected("slot_3", getString(R.string.file_3_label), it) }
    }

    private fun setupDeleteButton() {
        binding.btnDeleteFileMode.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            isDeleteMode = !isDeleteMode
            updateDeleteModeVisuals()
        }
    }

    private fun handleFileSelected(slotId: String, label: String, view: View) {
        if (isDeleteMode) {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            showResetConfirmationDialog(slotId, label)
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            startActivity(HubActivity.newIntent(this, slotId))
        }
    }

    private fun refreshFilePosters() {
        bindPoster("slot_1", binding.tvFile1Percent, binding.ivFile1Doodle, R.drawable.ic_file_doodle_1)
        bindPoster("slot_2", binding.tvFile2Percent, binding.ivFile2Doodle, R.drawable.ic_file_doodle_2)
        bindPoster("slot_3", binding.tvFile3Percent, binding.ivFile3Doodle, R.drawable.ic_file_doodle_3)
        updateDeleteModeVisuals()
    }

    private fun bindPoster(
        slotId: String,
        percentView: android.widget.TextView,
        doodleView: android.widget.ImageView,
        defaultDoodleRes: Int
    ) {
        val profile: PlayerProfile = MockProfileRepository.loadProfile(slotId)
        val percent = profile.completionPercent

        percentView.text = "$percent%"
        // Upgrades to the triumphant crowned buddy once 75%+ progress is reached!
        doodleView.setImageResource(
            if (percent >= 75) R.drawable.ic_file_doodle_3 else defaultDoodleRes
        )
    }

    private fun updateDeleteModeVisuals() {
        binding.btnDeleteFileMode.isSelected = isDeleteMode
        binding.tvDeleteHint.visibility = if (isDeleteMode) View.VISIBLE else View.INVISIBLE
        binding.tvDeleteButtonLabel.text = if (isDeleteMode) {
            getString(R.string.btn_cancel_delete)
        } else {
            getString(R.string.btn_delete_file)
        }

        val cardBg = if (isDeleteMode) R.drawable.bg_file_card_delete else R.drawable.bg_file_card
        binding.cardFile1.setBackgroundResource(cardBg)
        binding.cardFile2.setBackgroundResource(cardBg)
        binding.cardFile3.setBackgroundResource(cardBg)
    }

    private fun showResetConfirmationDialog(slotId: String, label: String) {
        AlertDialog.Builder(this)
            .setTitle("${getString(R.string.reset_confirm_title)} ($label)")
            .setMessage(getString(R.string.reset_confirm_message))
            .setPositiveButton(getString(R.string.confirm)) { _, _ ->
                MockProfileRepository.resetProfile(slotId)
                isDeleteMode = false
                refreshFilePosters()
                Snackbar.make(
                    binding.root,
                    "$label reiniciat correctament.",
                    Snackbar.LENGTH_SHORT
                ).show()
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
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
}
