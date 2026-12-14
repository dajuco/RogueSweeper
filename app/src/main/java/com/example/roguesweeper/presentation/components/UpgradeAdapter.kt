package com.example.roguesweeper.presentation.components

import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.roguesweeper.R
import com.example.roguesweeper.databinding.ItemUpgradeBinding
import com.example.roguesweeper.domain.model.Upgrade

class UpgradeAdapter(
    private var upgrades: List<Upgrade>,
    private var currentBalance: Int = 0,
    private val onBuyClicked: (Upgrade) -> Unit
) : RecyclerView.Adapter<UpgradeAdapter.UpgradeViewHolder>() {

    private val bounceInterpolator = OvershootInterpolator(2.5f)

    fun updateList(newUpgrades: List<Upgrade>, balance: Int = currentBalance) {
        upgrades = newUpgrades
        currentBalance = balance
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UpgradeViewHolder {
        val binding = ItemUpgradeBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return UpgradeViewHolder(binding)
    }

    override fun onBindViewHolder(holder: UpgradeViewHolder, position: Int) {
        holder.bind(upgrades[position])
    }

    override fun getItemCount(): Int = upgrades.size

    inner class UpgradeViewHolder(private val binding: ItemUpgradeBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(upgrade: Upgrade) {
            val context = binding.root.context
            val density = context.resources.displayMetrics.density

            val iconRes = when (upgrade.id) {
                "shield_capacity" -> R.drawable.ic_shield
                "initial_reveal" -> R.drawable.ic_grid
                "mine_value" -> R.drawable.ic_coin
                "radar" -> R.drawable.ic_radar
                "extra_lives" -> R.drawable.ic_heart
                else -> R.drawable.ic_star
            }
            binding.ivUpgradeIcon.setImageResource(iconRes)

            binding.tvUpgradeName.text = upgrade.name
            binding.tvUpgradeDesc.text = upgrade.description
            binding.tvUpgradeLevel.text = "NV. ${upgrade.level}/${upgrade.maxLevel}"

            // Chunky comic-outlined level blocks [■][■][□]
            binding.llLevelPips.removeAllViews()
            val pipWidth = (20 * density).toInt()
            val pipHeight = (10 * density).toInt()
            val pipGap = (4 * density).toInt()

            for (i in 1..upgrade.maxLevel) {
                val pip = View(context)
                val params = LinearLayout.LayoutParams(pipWidth, pipHeight).apply {
                    if (i < upgrade.maxLevel) marginEnd = pipGap
                }
                pip.layoutParams = params
                pip.setBackgroundResource(
                    if (i <= upgrade.level) R.drawable.bg_level_pip_filled
                    else R.drawable.bg_level_pip_empty
                )
                binding.llLevelPips.addView(pip)
            }

            if (upgrade.isMaxLevel) {
                binding.ivCostCoin.visibility = View.GONE
                binding.tvUpgradeCost.text = context.getString(R.string.max_level_reached)
                binding.tvUpgradeCost.setTextColor(
                    ContextCompat.getColor(context, R.color.success_bright)
                )
                binding.btnBuyUpgrade.isEnabled = false
                binding.btnBuyUpgrade.alpha = 0.9f
                binding.tvUpgradeLevel.setTextColor(
                    ContextCompat.getColor(context, R.color.success_bright)
                )
            } else {
                val canAfford = currentBalance >= upgrade.currentCost
                binding.ivCostCoin.visibility = View.VISIBLE
                binding.tvUpgradeCost.text = upgrade.currentCost.toString()
                binding.tvUpgradeCost.setTextColor(
                    ContextCompat.getColor(context, R.color.white)
                )
                binding.btnBuyUpgrade.isEnabled = true
                binding.btnBuyUpgrade.alpha = if (canAfford) 1.0f else 0.5f

                binding.tvUpgradeLevel.setTextColor(
                    ContextCompat.getColor(context, R.color.text_secondary)
                )
            }

            binding.btnBuyUpgrade.setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        if (v.isEnabled) v.animate().scaleX(0.91f).scaleY(0.91f).setDuration(55).start()
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setInterpolator(bounceInterpolator)
                            .setDuration(190)
                            .start()
                    }
                }
                false
            }

            binding.btnBuyUpgrade.setOnClickListener {
                it.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onBuyClicked(upgrade)
            }
        }
    }
}
