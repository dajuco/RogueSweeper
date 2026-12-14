package com.example.roguesweeper.presentation.screens

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.animation.OvershootInterpolator
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.GridLayoutManager
import com.example.roguesweeper.R
import com.example.roguesweeper.data.file.MockProfileRepository
import com.example.roguesweeper.databinding.ActivityGameBinding
import com.example.roguesweeper.domain.model.CampaignStage
import com.example.roguesweeper.domain.model.Cell
import com.example.roguesweeper.domain.model.PlayerProfile
import com.example.roguesweeper.presentation.components.BoardGridAdapter
import com.example.roguesweeper.presentation.components.SeamlessBoardDecoration
import com.example.roguesweeper.presentation.components.StageVisualTheme
import com.google.android.material.snackbar.Snackbar
import kotlin.random.Random

class GameActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGameBinding
    private lateinit var adapter: BoardGridAdapter
    private val bounceInterpolator = OvershootInterpolator(2.5f)

    private var slotId: String = "slot_1"
    private lateinit var profile: PlayerProfile
    private lateinit var stage: CampaignStage
    private lateinit var visualTheme: StageVisualTheme

    // Game state
    private var rows = 8
    private var cols = 8
    private var totalMines = 10
    private var coinMultiplier = 1.0f

    private lateinit var board: Array<Array<Cell>>
    private var isFirstClick = true
    private var currentLives = 1
    private var currentShields = 0
    private var remainingRadarCharges = 0
    private var sessionPoints = 0
    private var isGameOver = false
    private var isFlagMode = false

    companion object {
        private const val EXTRA_SLOT_ID = "extra_slot_id"
        private const val EXTRA_STAGE_INDEX = "extra_stage_index"

        fun newIntent(
            context: Context,
            slotId: String,
            stageIndex: Int = 0
        ): Intent {
            return Intent(context, GameActivity::class.java).apply {
                putExtra(EXTRA_SLOT_ID, slotId)
                putExtra(EXTRA_STAGE_INDEX, stageIndex)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityGameBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val density = resources.displayMetrics.density
        val padH = (14 * density).toInt()
        val padTopBase = (10 * density).toInt()
        val padBottomBase = (12 * density).toInt()

        ViewCompat.setOnApplyWindowInsetsListener(binding.gameRoot) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                systemBars.left + padH,
                systemBars.top + padTopBase,
                systemBars.right + padH,
                systemBars.bottom + padBottomBase
            )
            insets
        }

        slotId = intent.getStringExtra(EXTRA_SLOT_ID) ?: "slot_1"
        val stageIndex = intent.getIntExtra(EXTRA_STAGE_INDEX, 0)

        stage = CampaignStage.byIndex(stageIndex)
        visualTheme = StageVisualTheme.forStage(this, stage)

        rows = stage.boardSize.rows
        cols = stage.boardSize.cols
        totalMines = stage.totalMines
        coinMultiplier = stage.lootMultiplier

        profile = MockProfileRepository.loadProfile(slotId)
        currentLives = profile.maxLives
        currentShields = profile.maxShields
        remainingRadarCharges = profile.radarCharges

        board = Array(rows) { r ->
            Array(cols) { c -> Cell(row = r, col = c) }
        }

        setupViews()
        initializeBoard()
        applyUpgrades()
        updateHud()
        updateBossBanner(animate = false, hitOccurred = false)
        refreshBoard()
    }

    private fun setupViews() {
        // Apply progressive scene backdrop & world board frame!
        binding.gameRoot.setBackgroundResource(visualTheme.sceneBgRes)
        binding.cardBoard.setBackgroundResource(visualTheme.boardFrameRes)

        binding.tvGameStageInfo.text =
            "FASE ${stage.code}  •  ${stage.sceneTitle}  •  ${stage.multiplierText}"
        binding.tvGameStageInfo.setTextColor(visualTheme.worldAccentColor)

        // Boss encounter banner on Sublevel 3
        if (stage.isBoss) {
            binding.cardBossBanner.visibility = View.VISIBLE
            binding.ivBossAvatar.setImageResource(visualTheme.bossDrawableRes)
            binding.tvBossName.text = "CAP: ${stage.bossName}"
            binding.tvBossQuote.text = getString(visualTheme.bossIntroQuoteRes)
            binding.bossHealthBar.setStyle(stage.world.bossHpStyle)
            binding.bossHealthBar.setProgress(1f, animate = false)
        } else {
            binding.cardBossBanner.visibility = View.GONE
        }

        attachCartoonSquish(binding.btnSurrender)
        attachCartoonSquish(binding.btnModeReveal)
        attachCartoonSquish(binding.btnModeFlag)
        attachCartoonSquish(binding.btnUseRadar)

        binding.btnSurrender.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            showSurrenderDialog()
        }

        binding.btnModeReveal.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            setFlagMode(false)
        }
        binding.btnModeFlag.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            setFlagMode(true)
        }
        binding.btnUseRadar.setOnClickListener {
            handleUseRadar(it)
        }

        if (profile.radarCharges > 0) {
            binding.btnUseRadar.visibility = View.VISIBLE
        } else {
            binding.btnUseRadar.visibility = View.GONE
        }

        setFlagMode(false)

        adapter = BoardGridAdapter(
            cells = getFlattenedBoard(),
            cols = cols,
            visualTheme = visualTheme,
            onCellClick = { r, c -> handleCellClick(r, c) },
            onCellLongClick = { r, c -> toggleFlag(r, c) }
        )

        binding.rvBoardGrid.layoutManager = GridLayoutManager(this, cols)
        binding.rvBoardGrid.itemAnimator = null
        binding.rvBoardGrid.addItemDecoration(SeamlessBoardDecoration(this, adapter, visualTheme))
        binding.rvBoardGrid.adapter = adapter
    }

    private fun attachCartoonSquish(view: View) {
        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    if (v.isEnabled) {
                        v.animate().scaleX(0.92f).scaleY(0.92f).setDuration(60).start()
                    }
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

    private fun setFlagMode(flagActive: Boolean) {
        isFlagMode = flagActive
        binding.btnModeReveal.isSelected = !flagActive
        binding.btnModeFlag.isSelected = flagActive

        val white = ContextCompat.getColor(this, R.color.white)
        val muted = ContextCompat.getColor(this, R.color.text_secondary)

        if (!flagActive) {
            binding.tvModeReveal.setTextColor(white)
            binding.ivModeReveal.alpha = 1.0f
            binding.tvModeFlag.setTextColor(muted)
            binding.ivModeFlag.alpha = 0.75f
        } else {
            binding.tvModeReveal.setTextColor(muted)
            binding.ivModeReveal.alpha = 0.75f
            binding.tvModeFlag.setTextColor(white)
            binding.ivModeFlag.alpha = 1.0f
        }
    }

    private fun initializeBoard() {
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                board[r][c] = Cell(row = r, col = c)
            }
        }
    }

    private fun applyUpgrades() {
        val revealLevel = profile.initialRevealLevel
        if (revealLevel > 0) {
            val centerR = rows / 2
            val centerC = cols / 2
            val safeZone = mutableSetOf<Pair<Int, Int>>()
            for (dr in -1..1) {
                for (dc in -1..1) {
                    val nr = centerR + dr
                    val nc = centerC + dc
                    if (nr in 0 until rows && nc in 0 until cols) {
                        safeZone.add(nr to nc)
                    }
                }
            }
            generateMinesExcluding(safeZone)
            revealCellAndCount(centerR, centerC)

            // Levels 2 & 3 reveal extra safe starting pockets!
            var extraReveals = revealLevel - 1
            if (extraReveals > 0) {
                val candidates = mutableListOf<Pair<Int, Int>>()
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        if (!board[r][c].hasMine && !board[r][c].isRevealed && board[r][c].adjacentMines == 0) {
                            candidates.add(r to c)
                        }
                    }
                }
                candidates.shuffle()
                for ((er, ec) in candidates) {
                    if (extraReveals <= 0) break
                    if (!board[er][ec].isRevealed) {
                        revealCellAndCount(er, ec)
                        extraReveals--
                    }
                }
            }
            isFirstClick = false
        }
    }

    private fun generateMinesExcept(safeRow: Int, safeCol: Int) {
        generateMinesExcluding(setOf(safeRow to safeCol))
    }

    private fun generateMinesExcluding(excluded: Set<Pair<Int, Int>>) {
        val maxPossibleMines = (rows * cols - excluded.size).coerceAtLeast(1)
        val minesToPlace = totalMines.coerceAtMost(maxPossibleMines)
        var placed = 0
        while (placed < minesToPlace) {
            val r = Random.nextInt(rows)
            val c = Random.nextInt(cols)
            if ((r to c) in excluded || board[r][c].hasMine) continue

            board[r][c] = board[r][c].copy(hasMine = true)
            placed++
        }

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if (!board[r][c].hasMine) {
                    val count = countAdjacentMines(r, c)
                    board[r][c] = board[r][c].copy(adjacentMines = count)
                }
            }
        }
    }

    private fun countAdjacentMines(row: Int, col: Int): Int {
        var count = 0
        for (dr in -1..1) {
            for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val nr = row + dr
                val nc = col + dc
                if (nr in 0 until rows && nc in 0 until cols && board[nr][nc].hasMine) {
                    count++
                }
            }
        }
        return count
    }

    private fun handleUseRadar(view: View) {
        if (isGameOver || remainingRadarCharges <= 0) return

        if (isFirstClick) {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            Snackbar.make(binding.root, getString(R.string.radar_first_click_toast), Snackbar.LENGTH_SHORT).show()
            return
        }

        val hiddenMines = mutableListOf<Pair<Int, Int>>()
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val cell = board[r][c]
                if (cell.hasMine && !cell.isRevealed && !cell.isFlagged) {
                    hiddenMines.add(r to c)
                }
            }
        }

        if (hiddenMines.isEmpty()) {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            Snackbar.make(binding.root, getString(R.string.radar_no_mines_toast), Snackbar.LENGTH_SHORT).show()
            return
        }

        val (targetR, targetC) = hiddenMines.random()
        board[targetR][targetC] = board[targetR][targetC].copy(isFlagged = true)
        remainingRadarCharges--

        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        pulseView(binding.btnUseRadar)
        updateHud()
        refreshBoard()
        Snackbar.make(binding.root, getString(R.string.radar_marked_toast), Snackbar.LENGTH_SHORT).show()
    }

    private fun handleCellClick(row: Int, col: Int) {
        if (isGameOver) return

        val cell = board[row][col]

        if (cell.isRevealed) {
            if (cell.adjacentMines > 0) {
                handleChordClick(row, col)
            }
            return
        }

        if (isFlagMode) {
            toggleFlag(row, col)
            return
        }

        if (cell.isFlagged) return

        if (isFirstClick) {
            generateMinesExcept(row, col)
            isFirstClick = false
        }

        if (board[row][col].hasMine) {
            handleMineExplosion(row, col)
        } else {
            binding.rvBoardGrid.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            val revealedCount = revealCellAndCount(row, col)
            val mineValueBonus = profile.mineValueBonus
            sessionPoints += (revealedCount * 10 * mineValueBonus * coinMultiplier).toInt()
            pulseView(binding.cardHudPoints)
            updateHud()
            updateBossBanner(animate = true, hitOccurred = revealedCount >= 4)
            refreshBoard()
            checkVictoryCondition()
        }
    }

    private fun handleChordClick(row: Int, col: Int) {
        val cell = board[row][col]
        if (cell.adjacentMines <= 0) return

        var flaggedCount = 0
        for (dr in -1..1) {
            for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val nr = row + dr
                val nc = col + dc
                if (nr in 0 until rows && nc in 0 until cols && board[nr][nc].isFlagged) {
                    flaggedCount++
                }
            }
        }

        if (flaggedCount != cell.adjacentMines) return

        val unrevealedNeighbors = mutableListOf<Pair<Int, Int>>()
        for (dr in -1..1) {
            for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val nr = row + dr
                val nc = col + dc
                if (nr in 0 until rows && nc in 0 until cols) {
                    val neighbor = board[nr][nc]
                    if (!neighbor.isRevealed && !neighbor.isFlagged) {
                        unrevealedNeighbors.add(nr to nc)
                    }
                }
            }
        }

        if (unrevealedNeighbors.isEmpty()) return

        binding.rvBoardGrid.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)

        var shieldsConsumed = 0
        var livesConsumed = 0
        var safeCellsRevealed = 0

        for ((nr, nc) in unrevealedNeighbors) {
            val neighbor = board[nr][nc]
            if (neighbor.isRevealed) continue

            if (neighbor.hasMine) {
                board[nr][nc] = neighbor.copy(isRevealed = true)
                when {
                    currentShields > 0 -> {
                        currentShields--
                        shieldsConsumed++
                    }
                    currentLives > 1 -> {
                        currentLives--
                        livesConsumed++
                    }
                    else -> {
                        currentLives = 0
                        updateHud()
                        triggerGameOver(false)
                        return
                    }
                }
            } else {
                safeCellsRevealed += revealCellAndCount(nr, nc)
            }
        }

        if (shieldsConsumed > 0) {
            pulseView(binding.cardHudShields)
            shakeBoard()
            Snackbar.make(binding.root, getString(R.string.shield_saved_toast), Snackbar.LENGTH_SHORT).show()
        } else if (livesConsumed > 0) {
            pulseView(binding.cardHudLives)
            shakeBoard()
            Snackbar.make(binding.root, getString(R.string.life_saved_toast), Snackbar.LENGTH_SHORT).show()
        }

        if (safeCellsRevealed > 0) {
            val mineValueBonus = profile.mineValueBonus
            sessionPoints += (safeCellsRevealed * 10 * mineValueBonus * coinMultiplier).toInt()
            pulseView(binding.cardHudPoints)
        }

        updateHud()
        updateBossBanner(animate = true, hitOccurred = safeCellsRevealed >= 3)
        refreshBoard()
        checkVictoryCondition()
    }

    private fun handleMineExplosion(row: Int, col: Int) {
        val cell = board[row][col]
        binding.rvBoardGrid.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        shakeBoard()
        when {
            currentShields > 0 -> {
                currentShields--
                board[row][col] = cell.copy(isRevealed = true)
                pulseView(binding.cardHudShields)
                updateHud()
                refreshBoard()
                Snackbar.make(binding.root, getString(R.string.shield_saved_toast), Snackbar.LENGTH_SHORT).show()
                checkVictoryCondition()
            }
            currentLives > 1 -> {
                currentLives--
                board[row][col] = cell.copy(isRevealed = true)
                pulseView(binding.cardHudLives)
                updateHud()
                refreshBoard()
                Snackbar.make(binding.root, getString(R.string.life_saved_toast), Snackbar.LENGTH_SHORT).show()
                checkVictoryCondition()
            }
            else -> {
                currentLives = 0
                board[row][col] = cell.copy(isRevealed = true)
                updateHud()
                triggerGameOver(false)
            }
        }
    }

    private fun updateBossBanner(animate: Boolean, hitOccurred: Boolean) {
        if (!stage.isBoss) return

        var safeCovered = 0
        val totalSafe = (rows * cols - totalMines).coerceAtLeast(1)
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if (!board[r][c].hasMine && !board[r][c].isRevealed) {
                    safeCovered++
                }
            }
        }

        val hpRatio = if (isFirstClick) 1f else (safeCovered.toFloat() / totalSafe.toFloat()).coerceIn(0f, 1f)
        val hpPercent = (hpRatio * 100f).toInt().coerceIn(0, 100)

        binding.bossHealthBar.setProgress(hpRatio, animate = animate)
        binding.tvBossHpPercent.text = "$hpPercent%"

        when {
            hpRatio <= 0f -> {
                binding.tvBossQuote.text = getString(R.string.boss_defeated_quote)
            }
            hpRatio <= 0.30f -> {
                binding.tvBossQuote.text = getString(R.string.boss_low_hp_quote)
            }
            hitOccurred -> {
                binding.tvBossQuote.text = getString(R.string.boss_hurt_quote)
            }
        }

        if (hitOccurred) {
            animateBossHit()
        }
    }

    private fun animateBossHit() {
        binding.ivBossAvatar.animate()
            .scaleX(0.82f)
            .scaleY(1.16f)
            .rotation(-10f)
            .setDuration(70)
            .withEndAction {
                binding.ivBossAvatar.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .rotation(0f)
                    .setInterpolator(bounceInterpolator)
                    .setDuration(220)
                    .start()
            }
            .start()
    }

    private fun pulseView(target: View) {
        target.animate()
            .scaleX(1.14f)
            .scaleY(1.14f)
            .setDuration(80)
            .withEndAction {
                target.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setInterpolator(bounceInterpolator)
                    .setDuration(180)
                    .start()
            }
            .start()
    }

    private fun shakeBoard() {
        binding.cardBoard.animate()
            .translationX(16f)
            .setDuration(45)
            .withEndAction {
                binding.cardBoard.animate()
                    .translationX(-16f)
                    .setDuration(45)
                    .withEndAction {
                        binding.cardBoard.animate()
                            .translationX(0f)
                            .setInterpolator(bounceInterpolator)
                            .setDuration(90)
                            .start()
                    }
                    .start()
            }
            .start()
    }

    private fun revealCellAndCount(row: Int, col: Int): Int {
        if (row !in 0 until rows || col !in 0 until cols) return 0
        val cell = board[row][col]
        if (cell.isRevealed || cell.isFlagged || cell.hasMine) return 0

        board[row][col] = cell.copy(isRevealed = true)
        var count = 1

        if (cell.adjacentMines == 0) {
            for (dr in -1..1) {
                for (dc in -1..1) {
                    if (dr != 0 || dc != 0) {
                        count += revealCellAndCount(row + dr, col + dc)
                    }
                }
            }
        }
        return count
    }

    private fun toggleFlag(row: Int, col: Int) {
        if (isGameOver) return
        val cell = board[row][col]
        if (cell.isRevealed) return

        binding.rvBoardGrid.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        board[row][col] = cell.copy(isFlagged = !cell.isFlagged)
        refreshBoard()
        updateHud()
    }

    private fun checkVictoryCondition() {
        var nonMineCovered = 0
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if (!board[r][c].hasMine && !board[r][c].isRevealed) {
                    nonMineCovered++
                }
            }
        }

        if (nonMineCovered == 0) {
            triggerGameOver(true)
        }
    }

    private fun triggerGameOver(won: Boolean) {
        isGameOver = true
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if (board[r][c].hasMine) {
                    board[r][c] = board[r][c].copy(isRevealed = true)
                }
            }
        }
        refreshBoard()

        if (won && stage.isBoss) {
            binding.bossHealthBar.setProgress(0f, animate = true)
            binding.tvBossHpPercent.text = "0%"
            binding.tvBossQuote.text = getString(R.string.boss_defeated_quote)
            binding.ivBossAvatar.animate().rotation(22f).alpha(0.55f).setDuration(260).start()
        }

        val victoryBonus = if (won) stage.victoryBaseBonus else 0
        val totalEarned = sessionPoints + victoryBonus

        val wasNewUnlock = won && stage.index == profile.highestUnlockedStage &&
            stage.index < CampaignStage.MAX_STAGE_INDEX

        val updatedProfile = if (won) {
            profile.withStageCompleted(stage.index, totalEarned)
        } else {
            profile.copy(points = profile.points + totalEarned)
        }
        MockProfileRepository.saveProfile(updatedProfile)

        val title = when {
            won && stage.isBoss -> getString(R.string.boss_victory_title)
            won -> getString(R.string.victory_title)
            else -> getString(R.string.defeat_title)
        }

        val unlockLine = if (wasNewUnlock) {
            val next = CampaignStage.byIndex(stage.index + 1)
            "\n\n🔓 Desbloquejat: Fase ${next.code} (${next.sceneTitle})!"
        } else if (won && stage.index == CampaignStage.MAX_STAGE_INDEX) {
            "\n\n👑 Has completat tota la campanya de RogueSweeper!"
        } else {
            ""
        }

        val msg = if (won) {
            val baseMsg = if (stage.isBoss) {
                "${getString(R.string.boss_victory_message)} (${stage.bossName})"
            } else {
                getString(R.string.victory_message)
            }
            "$baseMsg\n\n• Escenari: ${stage.code} ${stage.sceneTitle} (${stage.multiplierText})\n" +
                "• Punts de ronda: $sessionPoints pts\n" +
                "• Bonus de fase: +$victoryBonus pts\n" +
                "• Total guanyat: $totalEarned pts$unlockLine"
        } else {
            "${getString(R.string.defeat_message)}\n\n" +
                "• Escenari: ${stage.code} ${stage.sceneTitle} (${stage.multiplierText})\n" +
                "• Punts assegurats: $sessionPoints pts\n" +
                "Transferits al teu saldo permanent."
        }

        val builder = AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(msg)
            .setCancelable(false)

        if (won && stage.index < CampaignStage.MAX_STAGE_INDEX) {
            val nextStage = CampaignStage.byIndex(stage.index + 1)
            builder.setPositiveButton("${getString(R.string.next_stage_btn)} (${nextStage.code})") { _, _ ->
                startActivity(newIntent(this, slotId, nextStage.index))
                finish()
            }
            builder.setNeutralButton(getString(R.string.claim_and_exit)) { _, _ ->
                finish()
            }
        } else {
            builder.setPositiveButton(getString(R.string.claim_and_exit)) { _, _ ->
                finish()
            }
        }

        builder.show()
    }

    private fun showSurrenderDialog() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.surrender_confirm_title))
            .setMessage("${getString(R.string.surrender_confirm_msg)}\n\nPunts assegurats fins ara: $sessionPoints pts")
            .setPositiveButton(getString(R.string.btn_surrender)) { _, _ ->
                if (sessionPoints > 0) {
                    val updatedProfile = profile.copy(points = profile.points + sessionPoints)
                    MockProfileRepository.saveProfile(updatedProfile)
                }
                finish()
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun updateHud() {
        var flaggedCount = 0
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if (board[r][c].isFlagged) flaggedCount++
            }
        }
        val remainingMines = (totalMines - flaggedCount).coerceAtLeast(0)
        binding.tvHudMines.text = remainingMines.toString()
        binding.tvHudLives.text = currentLives.toString()
        binding.tvHudShields.text = currentShields.toString()
        binding.tvHudPoints.text = sessionPoints.toString()

        if (profile.radarCharges > 0) {
            binding.tvRadarCount.text = remainingRadarCharges.toString()
            binding.btnUseRadar.isEnabled = remainingRadarCharges > 0
            binding.btnUseRadar.alpha = if (remainingRadarCharges > 0) 1.0f else 0.45f
        }
    }

    private fun getFlattenedBoard(): List<Cell> {
        val list = ArrayList<Cell>(rows * cols)
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                list.add(board[r][c])
            }
        }
        return list
    }

    private fun refreshBoard() {
        adapter.updateCells(getFlattenedBoard())
        binding.rvBoardGrid.invalidateItemDecorations()
    }
}
