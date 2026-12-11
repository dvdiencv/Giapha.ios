package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LocalPreferencesStore
import com.example.game.GameTableState
import com.example.game.VietnameseCardEngine
import com.example.model.BotDifficulty
import com.example.model.PlayingCard
import com.example.model.VietnameseGameType
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class OfflineGuestViewModel(
    private val prefsStore: LocalPreferencesStore,
) : ViewModel() {

    private val guestUid = "guest_local"

    val offlinePoints = prefsStore.offlinePointsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0L)
    val offlineWins = prefsStore.offlineWinsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0L)
    val offlineMatches = prefsStore.offlineMatchesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0L)

    private val _tableState = MutableStateFlow<GameTableState?>(null)
    val tableState = _tableState.asStateFlow()

    private val _awaitingDeal = MutableStateFlow(false)
    val awaitingDeal = _awaitingDeal.asStateFlow()

    private val _dealTriggerCount = MutableStateFlow(0)
    val dealTriggerCount = _dealTriggerCount.asStateFlow()

    private val _selectedCardIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedCardIds = _selectedCardIds.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner = _errorBanner.asStateFlow()

    private var botJob: Job? = null
    private var startMillis = 0L
    private var recordedThisMatch = false

    fun clearError() {
        _errorBanner.value = null
    }

    fun startMatch(gameType: VietnameseGameType, difficulty: BotDifficulty, playerName: String) {
        botJob?.cancel()
        _selectedCardIds.value = emptySet()
        recordedThisMatch = false
        startMillis = System.currentTimeMillis()
        val seats = listOf(
            Triple(guestUid, playerName, "lac_hong" to false),
            Triple("bot_1", "Máy 1", "trang_nguyen" to true),
            Triple("bot_2", "Máy 2", "hoa_sen" to true),
            Triple("bot_3", "Máy 3", "rong_vang" to true),
        )
        _tableState.value = VietnameseCardEngine.createNewMatch(
            gameType = gameType,
            difficulty = difficulty,
            isOnline = false,
            seats = seats,
        )
        _awaitingDeal.value = true
    }

    fun triggerDealCards() {
        val state = _tableState.value ?: return
        if (_awaitingDeal.value) {
            _awaitingDeal.value = false
            _dealTriggerCount.value += 1
            viewModelScope.launch {
                delay(850L)
                recordIfWon(state)
                runBotTurnsIfNeeded()
            }
        }
    }

    fun exitMatch() {
        botJob?.cancel()
        _tableState.value = null
        _awaitingDeal.value = false
        _selectedCardIds.value = emptySet()
    }

    fun toggleCard(card: PlayingCard) {
        val cur = _selectedCardIds.value
        _selectedCardIds.value = if (card.id in cur) cur - card.id else cur + card.id
    }

    fun moveSelectedCard(delta: Int) {
        val state = _tableState.value ?: return
        if (_selectedCardIds.value.size != 1) return
        val targetId = _selectedCardIds.value.first()
        val card = state.players.firstOrNull { it.uid == guestUid }?.hand?.firstOrNull { it.id == targetId } ?: return
        _tableState.value = VietnameseCardEngine.movePlayerCard(state, guestUid, card, delta)
    }

    fun reorderCard(cardId: String, targetIndex: Int) {
        val state = _tableState.value ?: return
        _tableState.value = VietnameseCardEngine.reorderPlayerCard(state, guestUid, cardId, targetIndex)
    }

    fun sortHand() {
        val state = _tableState.value ?: return
        _tableState.value = VietnameseCardEngine.sortPlayerHand(state, guestUid)
    }

    fun declareSam() {
        val state = _tableState.value ?: return
        val next = VietnameseCardEngine.declareSam(state, guestUid)
        if (next != state) {
            _tableState.value = next
            runBotTurnsIfNeeded()
        }
    }

    fun layPhomMelds(invalidMsg: String) {
        val state = _tableState.value ?: return
        val cur = state.players[state.currentTurnIndex]
        if (cur.uid != guestUid) return
        val selected = cur.hand.filter { it.id in _selectedCardIds.value }
        val next = VietnameseCardEngine.layPhomMelds(state, guestUid, selected)
        if (next == state) {
            _errorBanner.value = invalidMsg
        } else {
            _tableState.value = next
            _selectedCardIds.value = emptySet()
            recordIfWon(next)
            runBotTurnsIfNeeded()
        }
    }

    fun attachToPhomMeld(meldId: String, invalidMsg: String) {
        val state = _tableState.value ?: return
        val cur = state.players[state.currentTurnIndex]
        if (cur.uid != guestUid) return
        val selected = cur.hand.filter { it.id in _selectedCardIds.value }
        val next = VietnameseCardEngine.attachCardsToMeld(state, guestUid, meldId, selected)
        if (next == state) {
            _errorBanner.value = invalidMsg
        } else {
            _tableState.value = next
            _selectedCardIds.value = emptySet()
            recordIfWon(next)
            runBotTurnsIfNeeded()
        }
    }

    fun playSelected(invalidMsg: String) {
        if (_awaitingDeal.value) return
        val state = _tableState.value ?: return
        if (state.winnerUid != null) return
        val cur = state.players[state.currentTurnIndex]
        if (cur.uid != guestUid) return

        val selected = cur.hand.filter { it.id in _selectedCardIds.value }
        if (state.gameType == VietnameseGameType.PHOM) {
            if (state.phomPhase == "DISCARD" && selected.size == 1) {
                val next = VietnameseCardEngine.discardCardInPhom(state, selected.first())
                _tableState.value = next
                _selectedCardIds.value = emptySet()
                recordIfWon(next)
                runBotTurnsIfNeeded()
            } else {
                _errorBanner.value = invalidMsg
            }
            return
        }

        if (selected.isEmpty()) {
            _errorBanner.value = invalidMsg
            return
        }
        val next = VietnameseCardEngine.playCards(state, selected)
        if (next == state) {
            _errorBanner.value = invalidMsg
        } else {
            _tableState.value = next
            _selectedCardIds.value = emptySet()
            recordIfWon(next)
            runBotTurnsIfNeeded()
        }
    }

    fun passTurn() {
        if (_awaitingDeal.value) return
        val state = _tableState.value ?: return
        if (state.players[state.currentTurnIndex].uid != guestUid) return
        _tableState.value = VietnameseCardEngine.passTurn(state)
        _selectedCardIds.value = emptySet()
        runBotTurnsIfNeeded()
    }

    fun drawOrEatPhom(eat: Boolean) {
        if (_awaitingDeal.value) return
        val state = _tableState.value ?: return
        if (state.players[state.currentTurnIndex].uid != guestUid) return
        val next = VietnameseCardEngine.drawCardInPhom(state, eat)
        _tableState.value = next
        recordIfWon(next)
        runBotTurnsIfNeeded()
    }

    fun revealBaCay() {
        if (_awaitingDeal.value) return
        val state = _tableState.value ?: return
        val next = VietnameseCardEngine.revealBaCay(state)
        _tableState.value = next
        recordIfWon(next)
    }

    private fun runBotTurnsIfNeeded() {
        if (_awaitingDeal.value) return
        botJob?.cancel()
        botJob = viewModelScope.launch {
            while (true) {
                val state = _tableState.value ?: break
                if (state.winnerUid != null || state.gameType == VietnameseGameType.BA_CAY) break
                val cur = state.players[state.currentTurnIndex]
                if (!cur.bot) break
                val humanDone = state.players.firstOrNull { it.uid == guestUid }?.finishRank?.let { it > 0 } == true
                delay(if (humanDone) 340L else 700L)
                val latest = _tableState.value ?: break
                if (latest.winnerUid != null) break
                val next = when (latest.gameType) {
                    VietnameseGameType.TIEN_LEN_MN, VietnameseGameType.SAM_LOC -> {
                        val move = VietnameseCardEngine.chooseBotTienLenOrSamMove(latest)
                        if (move != null) VietnameseCardEngine.playCards(latest, move)
                        else VietnameseCardEngine.passTurn(latest)
                    }
                    VietnameseGameType.PHOM -> {
                        if (latest.phomPhase == "DRAW") {
                            val shouldEat = latest.difficulty != BotDifficulty.EASY &&
                                VietnameseCardEngine.canEatTopDiscardInPhom(latest)
                            VietnameseCardEngine.drawCardInPhom(latest, shouldEat)
                        } else {
                            VietnameseCardEngine.executeBotPhomPlayPhase(latest)
                        }
                    }
                    VietnameseGameType.BA_CAY -> latest
                }
                _tableState.value = next
                recordIfWon(next)
            }
        }
    }

    private fun recordIfWon(state: GameTableState) {
        val winner = state.winnerUid ?: return
        if (recordedThisMatch) return
        recordedThisMatch = true
        val won = winner == guestUid
        viewModelScope.launch {
            // Bot matches do not count toward ranking points, and guest matches stay local
            prefsStore.recordOfflineStats(won, 0L)
        }
    }
}
