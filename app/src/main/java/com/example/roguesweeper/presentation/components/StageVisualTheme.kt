package com.example.roguesweeper.presentation.components

import android.content.Context
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import com.example.roguesweeper.R
import com.example.roguesweeper.domain.model.CampaignStage
import com.example.roguesweeper.domain.model.CampaignWorld

/**
 * Paleta i recursos visuals resolts per a cada fase i món de la campanya.
 */
data class StageVisualTheme(
    @param:DrawableRes val sceneBgRes: Int,
    @param:DrawableRes val boardFrameRes: Int,
    @param:DrawableRes val bossDrawableRes: Int,
    @param:ColorInt val coveredFaceColor: Int,
    @param:ColorInt val coveredLipColor: Int,
    @param:ColorInt val coveredRimColor: Int,
    @param:ColorInt val revealedFloorColor: Int,
    @param:ColorInt val revealedShadowColor: Int,
    @param:ColorInt val worldAccentColor: Int,
    val bossIntroQuoteRes: Int
) {
    companion object {
        fun forStage(context: Context, stage: CampaignStage): StageVisualTheme {
            val sceneBg = when (stage.index) {
                0 -> R.drawable.bg_scene_1_1
                1 -> R.drawable.bg_scene_1_2
                2 -> R.drawable.bg_scene_1_3
                3 -> R.drawable.bg_scene_2_1
                4 -> R.drawable.bg_scene_2_2
                5 -> R.drawable.bg_scene_2_3
                6 -> R.drawable.bg_scene_3_1
                7 -> R.drawable.bg_scene_3_2
                else -> R.drawable.bg_scene_3_3
            }

            return when (stage.world) {
                CampaignWorld.MEADOW -> StageVisualTheme(
                    sceneBgRes = sceneBg,
                    boardFrameRes = R.drawable.bg_board_frame_meadow,
                    bossDrawableRes = R.drawable.ic_boss_soldier,
                    coveredFaceColor = ContextCompat.getColor(context, R.color.meadow_covered_face),
                    coveredLipColor = ContextCompat.getColor(context, R.color.meadow_covered_lip),
                    coveredRimColor = ContextCompat.getColor(context, R.color.meadow_covered_rim),
                    revealedFloorColor = ContextCompat.getColor(context, R.color.meadow_revealed_floor),
                    revealedShadowColor = ContextCompat.getColor(context, R.color.meadow_revealed_shadow),
                    worldAccentColor = ContextCompat.getColor(context, R.color.meadow_accent),
                    bossIntroQuoteRes = R.string.boss_soldier_intro
                )
                CampaignWorld.ORCHARD -> StageVisualTheme(
                    sceneBgRes = sceneBg,
                    boardFrameRes = R.drawable.bg_board_frame_orchard,
                    bossDrawableRes = R.drawable.ic_boss_apple,
                    coveredFaceColor = ContextCompat.getColor(context, R.color.orchard_covered_face),
                    coveredLipColor = ContextCompat.getColor(context, R.color.orchard_covered_lip),
                    coveredRimColor = ContextCompat.getColor(context, R.color.orchard_covered_rim),
                    revealedFloorColor = ContextCompat.getColor(context, R.color.orchard_revealed_floor),
                    revealedShadowColor = ContextCompat.getColor(context, R.color.orchard_revealed_shadow),
                    worldAccentColor = ContextCompat.getColor(context, R.color.orchard_accent),
                    bossIntroQuoteRes = R.string.boss_apple_intro
                )
                CampaignWorld.CASTLE -> StageVisualTheme(
                    sceneBgRes = sceneBg,
                    boardFrameRes = R.drawable.bg_cartoon_board_frame,
                    bossDrawableRes = R.drawable.ic_boss_dragon,
                    coveredFaceColor = ContextCompat.getColor(context, R.color.cell_covered_face),
                    coveredLipColor = ContextCompat.getColor(context, R.color.cell_covered_lip),
                    coveredRimColor = ContextCompat.getColor(context, R.color.cell_covered_rim),
                    revealedFloorColor = ContextCompat.getColor(context, R.color.board_revealed_blue),
                    revealedShadowColor = ContextCompat.getColor(context, R.color.board_revealed_shadow),
                    worldAccentColor = ContextCompat.getColor(context, R.color.castle_accent),
                    bossIntroQuoteRes = R.string.boss_dragon_intro
                )
            }
        }

        @DrawableRes
        fun bossDrawableForWorld(world: CampaignWorld): Int = when (world) {
            CampaignWorld.MEADOW -> R.drawable.ic_boss_soldier
            CampaignWorld.ORCHARD -> R.drawable.ic_boss_apple
            CampaignWorld.CASTLE -> R.drawable.ic_boss_dragon
        }
    }
}
