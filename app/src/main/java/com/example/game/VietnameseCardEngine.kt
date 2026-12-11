package com.example.game

import com.example.model.BotDifficulty
import com.example.model.ComboType
import com.example.model.PlayingCard
import com.example.model.Rank
import com.example.model.Suit
import com.example.model.VietnameseGameType

data class ComboInfo(
    val type: ComboType,
    val cards: List<PlayingCard>,
    val highCard: PlayingCard,
    val length: Int = cards.size,
    val straightPower: Int = highCard.tienLenScore,
)

data class LaidMeld(
    val id: String,
    val ownerUid: String,
    val ownerName: String,
    val cards: List<PlayingCard>,
)

data class PlayerTableState(
    val uid: String,
    val name: String,
    val avatarId: String,
    val bot: Boolean,
    val hand: List<PlayingCard>,
    val passedThisRound: Boolean = false,
    val eatenCards: List<PlayingCard> = emptyList(),
    val melds: List<List<PlayingCard>> = emptyList(),
    val score: Int = 0,
    val hasLaidDown: Boolean = false,
    val declaredSam: Boolean = false,
    val finishRank: Int = 0, // 0 = still playing, 1 = Nhất, 2 = Nhì, 3 = Ba, 4 = Bét
)

data class GameTableState(
    val gameType: VietnameseGameType,
    val difficulty: BotDifficulty,
    val isOnline: Boolean,
    val players: List<PlayerTableState>,
    val currentTurnIndex: Int,
    val lastPlayerIndex: Int?,
    val lastComboCards: List<PlayingCard>,
    val deck: List<PlayingCard>,
    val discardPile: List<PlayingCard>,
    val phomPhase: String = "DRAW", // DRAW, DISCARD, REVEAL
    val roundNumber: Int = 1,
    val turnCount: Int = 0,
    val winnerUid: String? = null,
    val summaryNoteVi: String = "",
    val summaryNoteEn: String = "",
    val statusLogVi: String = "",
    val statusLogEn: String = "",
    val laidMelds: List<LaidMeld> = emptyList(),
    val samDeclarerUid: String? = null,
    val threeSpadeRequired: Boolean = false,
    val baCayDealerUid: String? = null,
    val finishOrderUids: List<String> = emptyList(),
)

object VietnameseCardEngine {

    fun rankTitleVi(rank: Int, totalPlayers: Int): String = when {
        rank == 1 -> "Nhất"
        rank == totalPlayers -> "Bét"
        rank == 2 -> "Nhì"
        rank == 3 -> "Ba"
        else -> "Hạng $rank"
    }

    fun rankTitleEn(rank: Int, totalPlayers: Int): String = when {
        rank == 1 -> "1st"
        rank == totalPlayers -> "Last"
        rank == 2 -> "2nd"
        rank == 3 -> "3rd"
        else -> "#$rank"
    }

    fun createNewMatch(
        gameType: VietnameseGameType,
        difficulty: BotDifficulty,
        isOnline: Boolean,
        seats: List<Triple<String, String, Pair<String, Boolean>>>, // (uid, name, (avatarId, isBot))
    ): GameTableState {
        val count = seats.size.coerceIn(2, 4)
        val activeSeats = seats.take(count)

        return when (gameType) {
            VietnameseGameType.TIEN_LEN_MN -> createTienLenOrSam(
                gameType = gameType,
                cardsPerPlayer = 13,
                difficulty = difficulty,
                isOnline = isOnline,
                seats = activeSeats,
            )

            VietnameseGameType.SAM_LOC -> createTienLenOrSam(
                gameType = gameType,
                cardsPerPlayer = 10,
                difficulty = difficulty,
                isOnline = isOnline,
                seats = activeSeats,
            )

            VietnameseGameType.PHOM -> createPhom(
                difficulty = difficulty,
                isOnline = isOnline,
                seats = activeSeats,
            )

            VietnameseGameType.BA_CAY -> createBaCay(
                difficulty = difficulty,
                isOnline = isOnline,
                seats = activeSeats,
            )
        }
    }

    private fun createTienLenOrSam(
        gameType: VietnameseGameType,
        cardsPerPlayer: Int,
        difficulty: BotDifficulty,
        isOnline: Boolean,
        seats: List<Triple<String, String, Pair<String, Boolean>>>,
    ): GameTableState {
        val shuffled = PlayingCard.standardDeck().shuffled()
        val players = seats.mapIndexed { idx, (uid, name, meta) ->
            val hand = shuffled.subList(idx * cardsPerPlayer, (idx + 1) * cardsPerPlayer).sorted()
            PlayerTableState(
                uid = uid,
                name = name,
                avatarId = meta.first,
                bot = meta.second,
                hand = hand,
            )
        }

        // Check Tới Trắng in Tiến Lên Miền Nam
        if (gameType == VietnameseGameType.TIEN_LEN_MN) {
            val instantWinner = players.firstOrNull { checkTienLenToiTrang(it.hand) != null }
            if (instantWinner != null) {
                val reason = checkTienLenToiTrang(instantWinner.hand)!!
                val firstIdx = players.indexOf(instantWinner)
                val othersSorted = players.filter { it.uid != instantWinner.uid }
                    .sortedBy { it.hand.sumOf { c -> c.rank.tienLenPower } }
                val orderedUids = listOf(instantWinner.uid) + othersSorted.map { it.uid }
                val rankedPlayers = players.map { p ->
                    p.copy(finishRank = orderedUids.indexOf(p.uid) + 1)
                }
                return GameTableState(
                    gameType = gameType,
                    difficulty = difficulty,
                    isOnline = isOnline,
                    players = rankedPlayers,
                    currentTurnIndex = firstIdx,
                    lastPlayerIndex = firstIdx,
                    lastComboCards = emptyList(),
                    deck = emptyList(),
                    discardPile = emptyList(),
                    roundNumber = 1,
                    turnCount = 1,
                    winnerUid = instantWinner.uid,
                    finishOrderUids = orderedUids,
                    summaryNoteVi = "${instantWinner.name} Tới Trắng (${reason.first})!",
                    summaryNoteEn = "${instantWinner.name} Instant Win (${reason.second})!",
                    statusLogVi = "${instantWinner.name} Tới Trắng (${reason.first})!",
                    statusLogEn = "${instantWinner.name} Instant Win (${reason.second})!",
                )
            }
        }

        val threeSpade = PlayingCard(Rank.R3, Suit.SPADE)
        val threeSpadeIdx = if (gameType == VietnameseGameType.TIEN_LEN_MN) {
            players.indexOfFirst { p -> threeSpade in p.hand }
        } else -1

        val firstIndex = if (threeSpadeIdx >= 0) {
            threeSpadeIdx
        } else {
            players.indices.minByOrNull { idx ->
                players[idx].hand.minOfOrNull { it.tienLenScore } ?: Int.MAX_VALUE
            } ?: 0
        }

        val mustPlayThreeSpade = gameType == VietnameseGameType.TIEN_LEN_MN && threeSpadeIdx >= 0
        val starterName = players[firstIndex].name
        val logVi = if (mustPlayThreeSpade) {
            "Ván mới! $starterName cầm 3♠ đi trước."
        } else if (gameType == VietnameseGameType.SAM_LOC) {
            "Sâm Lốc bắt đầu! $starterName đi trước (có thể Báo Sâm)."
        } else {
            "Ván mới bắt đầu! $starterName đi trước."
        }
        val logEn = if (mustPlayThreeSpade) {
            "New match! $starterName holds 3♠ and leads."
        } else if (gameType == VietnameseGameType.SAM_LOC) {
            "Sam Loc started! $starterName leads (Declare Sam available)."
        } else {
            "Match started! $starterName goes first."
        }

        return GameTableState(
            gameType = gameType,
            difficulty = difficulty,
            isOnline = isOnline,
            players = players,
            currentTurnIndex = firstIndex,
            lastPlayerIndex = null,
            lastComboCards = emptyList(),
            deck = emptyList(),
            discardPile = emptyList(),
            roundNumber = 1,
            turnCount = 0,
            statusLogVi = logVi,
            statusLogEn = logEn,
            threeSpadeRequired = mustPlayThreeSpade,
        )
    }

    fun checkTienLenToiTrang(hand: List<PlayingCard>): Pair<String, String>? {
        if (hand.size < 13) return null
        val byRank = hand.groupBy { it.rank }
        if ((byRank[Rank.R2]?.size ?: 0) == 4) {
            return "Tứ quý Heo" to "Four 2s"
        }
        val dragonRanks = Rank.entries.filter { it != Rank.R2 }
        if (dragonRanks.all { (byRank[it]?.size ?: 0) >= 1 }) {
            return "Sảnh rồng" to "Dragon Straight"
        }
        val pairCount = byRank.values.sumOf { it.size / 2 }
        if (pairCount >= 6) {
            return "6 Đôi" to "6 Pairs"
        }
        val pairPowers = byRank.filter { it.key != Rank.R2 && it.value.size >= 2 }
            .keys.map { it.tienLenPower }.sorted()
        var consecutive = 1
        for (i in 1 until pairPowers.size) {
            if (pairPowers[i] == pairPowers[i - 1] + 1) {
                consecutive++
                if (consecutive >= 5) return "5 Đôi thông" to "5 Consecutive Pairs"
            } else {
                consecutive = 1
            }
        }
        return null
    }

    private fun createPhom(
        difficulty: BotDifficulty,
        isOnline: Boolean,
        seats: List<Triple<String, String, Pair<String, Boolean>>>,
    ): GameTableState {
        val shuffled = PlayingCard.standardDeck().shuffled()
        var offset = 0
        val players = seats.mapIndexed { idx, (uid, name, meta) ->
            val count = if (idx == 0) 10 else 9
            val hand = shuffled.subList(offset, offset + count).sorted()
            offset += count
            PlayerTableState(
                uid = uid,
                name = name,
                avatarId = meta.first,
                bot = meta.second,
                hand = hand,
            )
        }
        val remainingDeck = shuffled.drop(offset)
        return GameTableState(
            gameType = VietnameseGameType.PHOM,
            difficulty = difficulty,
            isOnline = isOnline,
            players = players,
            currentTurnIndex = 0,
            lastPlayerIndex = null,
            lastComboCards = emptyList(),
            deck = remainingDeck,
            discardPile = emptyList(),
            phomPhase = "DISCARD",
            roundNumber = 1,
            turnCount = 0,
            statusLogVi = "Phỏm bắt đầu! ${players[0].name} đánh lá đầu tiên.",
            statusLogEn = "Phom started! ${players[0].name} discards first.",
        )
    }

    private fun createBaCay(
        difficulty: BotDifficulty,
        isOnline: Boolean,
        seats: List<Triple<String, String, Pair<String, Boolean>>>,
    ): GameTableState {
        val shuffled = PlayingCard.baCayDeck().shuffled()
        val players = seats.mapIndexed { idx, (uid, name, meta) ->
            val hand = shuffled.subList(idx * 3, (idx + 1) * 3).sorted()
            val total = hand.sumOf { it.rank.baCayValue }
            val modScore = total % 10
            val displayScore = if (modScore == 0) 10 else modScore
            PlayerTableState(
                uid = uid,
                name = name,
                avatarId = meta.first,
                bot = meta.second,
                hand = hand,
                score = displayScore,
            )
        }
        return GameTableState(
            gameType = VietnameseGameType.BA_CAY,
            difficulty = difficulty,
            isOnline = isOnline,
            players = players,
            currentTurnIndex = 0,
            lastPlayerIndex = null,
            lastComboCards = emptyList(),
            deck = emptyList(),
            discardPile = emptyList(),
            phomPhase = "REVEAL",
            roundNumber = 1,
            turnCount = 1,
            statusLogVi = "Đã chia 3 lá! Chạm từng lá để nặn hoặc Lật Bài.",
            statusLogEn = "3 cards dealt! Tap cards or press Reveal to compare.",
            baCayDealerUid = players.first().uid,
        )
    }

    fun isBaCaySap(hand: List<PlayingCard>): Boolean =
        hand.size == 3 && hand.all { it.rank == hand[0].rank }

    fun baCayScoreLabel(hand: List<PlayingCard>, score: Int, isVi: Boolean): String {
        if (isBaCaySap(hand)) {
            return if (isVi) "Sáp ${hand[0].rank.label}" else "Trips ${hand[0].rank.label}"
        }
        return if (score == 10) {
            if (isVi) "10 điểm (Mười)" else "10 pts (Perfect)"
        } else {
            if (isVi) "$score điểm" else "$score pts"
        }
    }

    private fun baCayHandStrength(player: PlayerTableState): Int {
        val hand = player.hand
        if (isBaCaySap(hand)) {
            val sapRank = if (hand[0].rank == Rank.RA) 14 else hand[0].rank.baCayValue
            return 10_000 + sapRank * 100
        }
        val maxCard = hand.maxOfOrNull { baCayCardRank(it) } ?: 0
        return player.score * 100 + maxCard
    }

    fun revealBaCay(state: GameTableState): GameTableState {
        if (state.gameType != VietnameseGameType.BA_CAY || state.winnerUid != null) return state
        val sortedByStrength = state.players.sortedByDescending { baCayHandStrength(it) }
        val orderedUids = sortedByStrength.map { it.uid }
        val rankedPlayers = state.players.map { p ->
            p.copy(finishRank = orderedUids.indexOf(p.uid) + 1)
        }
        val winner = sortedByStrength.first()
        val labelVi = baCayScoreLabel(winner.hand, winner.score, isVi = true)
        val labelEn = baCayScoreLabel(winner.hand, winner.score, isVi = false)

        return state.copy(
            players = rankedPlayers,
            winnerUid = winner.uid,
            finishOrderUids = orderedUids,
            summaryNoteVi = "${winner.name} Nhất với $labelVi!",
            summaryNoteEn = "${winner.name} 1st with $labelEn!",
            statusLogVi = "Kết quả Ba Cây: ${winner.name} ($labelVi) về Nhất!",
            statusLogEn = "Three Cards result: ${winner.name} ($labelEn) places 1st!",
        )
    }

    private fun baCayCardRank(card: PlayingCard): Int {
        val suitOrder = when (card.suit) {
            Suit.DIAMOND -> 3
            Suit.HEART -> 2
            Suit.CLUB -> 1
            Suit.SPADE -> 0
        }
        val rankOrder = if (card.rank == Rank.RA) 14 else card.rank.baCayValue
        return suitOrder * 20 + rankOrder
    }

    // --- HAND ARRANGEMENT (SORT LEFT / RIGHT & AUTO SORT) ---

    fun movePlayerCard(
        state: GameTableState,
        uid: String,
        card: PlayingCard,
        delta: Int,
    ): GameTableState {
        if (delta == 0) return state
        return state.copy(
            players = state.players.map { p ->
                if (p.uid != uid) p
                else {
                    val idx = p.hand.indexOfFirst { it.id == card.id }
                    if (idx < 0) p
                    else {
                        val target = (idx + delta).coerceIn(0, p.hand.lastIndex)
                        if (target == idx) p
                        else {
                            val mutable = p.hand.toMutableList()
                            val item = mutable.removeAt(idx)
                            mutable.add(target, item)
                            p.copy(hand = mutable)
                        }
                    }
                }
            }
        )
    }

    fun reorderPlayerCard(
        state: GameTableState,
        uid: String,
        cardId: String,
        targetIndex: Int,
    ): GameTableState {
        return state.copy(
            players = state.players.map { p ->
                if (p.uid != uid) p
                else {
                    val idx = p.hand.indexOfFirst { it.id == cardId }
                    if (idx < 0) p
                    else {
                        val clamped = targetIndex.coerceIn(0, p.hand.lastIndex)
                        if (clamped == idx) p
                        else {
                            val mutable = p.hand.toMutableList()
                            val item = mutable.removeAt(idx)
                            mutable.add(clamped, item)
                            p.copy(hand = mutable)
                        }
                    }
                }
            }
        )
    }

    fun sortPlayerHand(state: GameTableState, uid: String): GameTableState {
        return state.copy(
            players = state.players.map { p ->
                if (p.uid != uid) p
                else {
                    val sorted = if (state.gameType == VietnameseGameType.PHOM) {
                        val (melds, deadwood) = findBestPhomMelds(p.hand)
                        melds.flatten() + deadwood.sortedBy { phomSeqRank(it.rank) * 4 + it.suit.order }
                    } else {
                        p.hand.sorted()
                    }
                    p.copy(hand = sorted)
                }
            }
        )
    }

    // --- TIẾN LÊN MIỀN NAM & SÂM LỐC (MULTI-PLACE 1ST, 2ND, 3RD, LAST CONTINUATION) ---

    fun detectCombo(cards: List<PlayingCard>, gameType: VietnameseGameType): ComboInfo {
        if (cards.isEmpty()) return ComboInfo(ComboType.INVALID, emptyList(), PlayingCard(Rank.R3, Suit.SPADE))
        val sorted = cards.sorted()
        val n = sorted.size

        if (n == 1) {
            return ComboInfo(ComboType.SINGLE, sorted, sorted.last(), straightPower = sorted.last().tienLenScore)
        }
        if (n == 2 && sorted[0].rank == sorted[1].rank) {
            return ComboInfo(ComboType.PAIR, sorted, sorted.last(), straightPower = sorted.last().tienLenScore)
        }
        if (n == 3 && sorted.all { it.rank == sorted[0].rank }) {
            return ComboInfo(ComboType.TRIPLE, sorted, sorted.last(), straightPower = sorted.last().tienLenScore)
        }
        if (n == 4 && sorted.all { it.rank == sorted[0].rank }) {
            return ComboInfo(ComboType.FOUR_OF_A_KIND, sorted, sorted.last(), straightPower = sorted.last().tienLenScore)
        }

        if (n >= 6 && n % 2 == 0 && sorted.none { it.rank == Rank.R2 }) {
            var isPairs = true
            for (i in 0 until n step 2) {
                if (sorted[i].rank != sorted[i + 1].rank) {
                    isPairs = false
                    break
                }
                if (i >= 2 && sorted[i].rank.tienLenPower != sorted[i - 2].rank.tienLenPower + 1) {
                    isPairs = false
                    break
                }
            }
            if (isPairs) {
                return ComboInfo(ComboType.CONSECUTIVE_PAIRS, sorted, sorted.last(), n / 2, sorted.last().tienLenScore)
            }
        }

        if (n >= 3) {
            if (gameType == VietnameseGameType.SAM_LOC) {
                val standardNo2 = sorted.none { it.rank == Rank.R2 } && isConsecutive(sorted.map { it.rank.tienLenPower })
                if (standardNo2) {
                    return ComboInfo(ComboType.STRAIGHT, sorted, sorted.last(), n, sorted.last().rank.tienLenPower)
                }
                val lowSorted = sorted.sortedBy { phomSeqRank(it.rank) }
                if (isConsecutive(lowSorted.map { phomSeqRank(it.rank) })) {
                    return ComboInfo(
                        type = ComboType.STRAIGHT,
                        cards = lowSorted,
                        highCard = lowSorted.last(),
                        length = n,
                        straightPower = phomSeqRank(lowSorted.last().rank),
                    )
                }
            } else {
                if (sorted.none { it.rank == Rank.R2 } && isConsecutive(sorted.map { it.rank.tienLenPower })) {
                    return ComboInfo(ComboType.STRAIGHT, sorted, sorted.last(), n, sorted.last().tienLenScore)
                }
            }
        }

        return ComboInfo(ComboType.INVALID, sorted, sorted.last())
    }

    private fun isConsecutive(values: List<Int>): Boolean {
        for (i in 1 until values.size) {
            if (values[i] != values[i - 1] + 1) return false
        }
        return true
    }

    fun canBeat(
        selected: List<PlayingCard>,
        tableCards: List<PlayingCard>,
        gameType: VietnameseGameType,
        remainingHandCountAfterPlay: Int,
        requireThreeSpade: Boolean = false,
    ): Boolean {
        val next = detectCombo(selected, gameType)
        if (next.type == ComboType.INVALID) return false

        if (requireThreeSpade && tableCards.isEmpty()) {
            val threeSpade = PlayingCard(Rank.R3, Suit.SPADE)
            if (threeSpade !in selected) return false
        }

        if (gameType == VietnameseGameType.SAM_LOC &&
            remainingHandCountAfterPlay == 0 &&
            selected.any { it.rank == Rank.R2 }
        ) {
            return false
        }

        if (tableCards.isEmpty()) return true
        val prev = detectCombo(tableCards, gameType)
        if (prev.type == ComboType.INVALID) return true

        if (gameType == VietnameseGameType.TIEN_LEN_MN) {
            if (next.type == ComboType.CONSECUTIVE_PAIRS && next.length == 3 &&
                prev.type == ComboType.SINGLE && prev.highCard.rank == Rank.R2
            ) return true

            if (next.type == ComboType.FOUR_OF_A_KIND) {
                if (prev.highCard.rank == Rank.R2 && (prev.type == ComboType.SINGLE || prev.type == ComboType.PAIR)) {
                    return true
                }
                if (prev.type == ComboType.CONSECUTIVE_PAIRS && prev.length == 3) return true
            }

            if (next.type == ComboType.CONSECUTIVE_PAIRS && next.length >= 4) {
                if (prev.highCard.rank == Rank.R2 && (prev.type == ComboType.SINGLE || prev.type == ComboType.PAIR)) {
                    return true
                }
                if (prev.type == ComboType.FOUR_OF_A_KIND) return true
                if (prev.type == ComboType.CONSECUTIVE_PAIRS && prev.length < next.length) return true
            }
        } else if (gameType == VietnameseGameType.SAM_LOC) {
            if (next.type == ComboType.FOUR_OF_A_KIND &&
                prev.type == ComboType.SINGLE && prev.highCard.rank == Rank.R2
            ) return true
        }

        if (next.type != prev.type || next.length != prev.length) return false

        return if (gameType == VietnameseGameType.SAM_LOC) {
            if (next.type == ComboType.STRAIGHT) {
                next.straightPower > prev.straightPower
            } else {
                next.highCard.rank.tienLenPower > prev.highCard.rank.tienLenPower
            }
        } else {
            next.highCard.tienLenScore > prev.highCard.tienLenScore
        }
    }

    fun declareSam(state: GameTableState, uid: String): GameTableState {
        if (state.gameType != VietnameseGameType.SAM_LOC || state.turnCount != 0 || state.winnerUid != null) {
            return state
        }
        val idx = state.players.indexOfFirst { it.uid == uid }
        if (idx < 0) return state
        val player = state.players[idx]
        return state.copy(
            players = state.players.mapIndexed { i, p ->
                if (i == idx) p.copy(declaredSam = true, passedThisRound = false) else p
            },
            currentTurnIndex = idx,
            lastPlayerIndex = null,
            lastComboCards = emptyList(),
            samDeclarerUid = uid,
            statusLogVi = "⚡ ${player.name} Báo Sâm! Ai chặn được sẽ thắng ngay.",
            statusLogEn = "⚡ ${player.name} declared Sam! Block once to win.",
        )
    }

    fun playCards(state: GameTableState, cards: List<PlayingCard>): GameTableState {
        if (state.winnerUid != null) return state
        val player = state.players[state.currentTurnIndex]
        if (player.finishRank > 0) return state
        val sortedPlay = detectCombo(cards, state.gameType).cards.ifEmpty { cards.sorted() }
        if (!player.hand.containsAll(sortedPlay)) return state
        val remaining = player.hand.toMutableList().apply { removeAll(sortedPlay) }

        val mustThreeSpade = state.gameType == VietnameseGameType.TIEN_LEN_MN &&
            state.threeSpadeRequired && state.turnCount == 0

        if (!canBeat(sortedPlay, state.lastComboCards, state.gameType, remaining.size, mustThreeSpade)) {
            return state
        }

        val cardText = sortedPlay.joinToString(" ") { "${it.rank.label}${it.suit.symbol}" }

        // Sâm Lốc: If someone blocks a Sam declarer -> Bắt Sâm immediately ends match with rankings
        val declarer = state.samDeclarerUid
        if (state.gameType == VietnameseGameType.SAM_LOC &&
            declarer != null &&
            declarer != player.uid &&
            state.lastComboCards.isNotEmpty()
        ) {
            val updatedPlayers = state.players.mapIndexed { idx, p ->
                if (idx == state.currentTurnIndex) p.copy(hand = remaining) else p
            }
            val declarerName = updatedPlayers.firstOrNull { it.uid == declarer }?.name ?: "Player"
            val orderedUids = listOf(player.uid) +
                updatedPlayers.filter { it.uid != player.uid && it.uid != declarer }.map { it.uid } +
                listOf(declarer)
            val rankedPlayers = updatedPlayers.map { p ->
                p.copy(finishRank = orderedUids.indexOf(p.uid) + 1)
            }
            val noteVi = "${player.name} Bắt Sâm của $declarerName ($cardText)!"
            val noteEn = "${player.name} caught $declarerName's Sam ($cardText)!"
            return state.copy(
                players = rankedPlayers,
                lastPlayerIndex = state.currentTurnIndex,
                lastComboCards = sortedPlay,
                turnCount = state.turnCount + 1,
                winnerUid = player.uid,
                finishOrderUids = orderedUids,
                summaryNoteVi = noteVi,
                summaryNoteEn = noteEn,
                statusLogVi = noteVi,
                statusLogEn = noteEn,
            )
        }

        // Player just emptied their hand!
        if (remaining.isEmpty()) {
            val newFinishRank = state.finishOrderUids.size + 1
            val updatedOrder = state.finishOrderUids + player.uid
            val updatedPlayers = state.players.mapIndexed { idx, p ->
                if (idx == state.currentTurnIndex) {
                    p.copy(hand = emptyList(), finishRank = newFinishRank, passedThisRound = true)
                } else p
            }

            val stillPlaying = updatedPlayers.filter { it.finishRank == 0 }
            val rankLabelVi = rankTitleVi(newFinishRank, updatedPlayers.size)
            val rankLabelEn = rankTitleEn(newFinishRank, updatedPlayers.size)

            // Match finishes when 1 or fewer active players remain
            if (stillPlaying.size <= 1) {
                val finalOrder = if (stillPlaying.size == 1) updatedOrder + stillPlaying.first().uid else updatedOrder
                val finalPlayers = updatedPlayers.map { p ->
                    val r = finalOrder.indexOf(p.uid) + 1
                    p.copy(finishRank = r)
                }
                val firstPlace = finalPlayers.firstOrNull { it.finishRank == 1 } ?: player
                val isSamWin = state.gameType == VietnameseGameType.SAM_LOC && declarer == firstPlace.uid
                val podiumVi = finalOrder.mapIndexed { i, uid ->
                    val name = finalPlayers.first { it.uid == uid }.name
                    "${rankTitleVi(i + 1, finalPlayers.size)}: $name"
                }.joinToString(" • ")
                val podiumEn = finalOrder.mapIndexed { i, uid ->
                    val name = finalPlayers.first { it.uid == uid }.name
                    "${rankTitleEn(i + 1, finalPlayers.size)}: $name"
                }.joinToString(" • ")

                return state.copy(
                    players = finalPlayers,
                    lastPlayerIndex = state.currentTurnIndex,
                    lastComboCards = sortedPlay,
                    turnCount = state.turnCount + 1,
                    winnerUid = firstPlace.uid,
                    finishOrderUids = finalOrder,
                    threeSpadeRequired = false,
                    summaryNoteVi = if (isSamWin) "${firstPlace.name} Báo Sâm thành công! $podiumVi" else podiumVi,
                    summaryNoteEn = if (isSamWin) "${firstPlace.name} Sam Sweep! $podiumEn" else podiumEn,
                    statusLogVi = "Kết thúc ván! $podiumVi",
                    statusLogEn = "Match complete! $podiumEn",
                )
            }

            // Continue playing for 2nd, 3rd, and Last place!
            val nextIdx = nextActivePlayerIndex(updatedPlayers, state.currentTurnIndex)
            val activeStillInRound = stillPlaying.filter { !it.passedThisRound }
            val resetForNextTurn = activeStillInRound.isEmpty()
            val nextPlayers = if (resetForNextTurn) {
                updatedPlayers.map { p -> if (p.finishRank == 0) p.copy(passedThisRound = false) else p }
            } else updatedPlayers

            return state.copy(
                players = nextPlayers,
                currentTurnIndex = nextIdx,
                lastPlayerIndex = if (resetForNextTurn) null else state.currentTurnIndex,
                lastComboCards = if (resetForNextTurn) emptyList() else sortedPlay,
                roundNumber = if (resetForNextTurn) state.roundNumber + 1 else state.roundNumber,
                turnCount = state.turnCount + 1,
                finishOrderUids = updatedOrder,
                threeSpadeRequired = false,
                statusLogVi = "🏅 ${player.name} về $rankLabelVi! Tiếp tục chơi phân hạng tiếp theo.",
                statusLogEn = "🏅 ${player.name} finished $rankLabelEn! Play continues for remaining places.",
            )
        }

        val updatedPlayers = state.players.mapIndexed { idx, p ->
            if (idx == state.currentTurnIndex) p.copy(hand = remaining)
            else p
        }

        val nextIdx = nextActivePlayerIndex(updatedPlayers, state.currentTurnIndex)
        val wasBomb = state.lastComboCards.isNotEmpty() &&
            detectCombo(state.lastComboCards, state.gameType).highCard.rank == Rank.R2 &&
            detectCombo(sortedPlay, state.gameType).type in listOf(ComboType.FOUR_OF_A_KIND, ComboType.CONSECUTIVE_PAIRS)

        val baoOneVi = if (state.gameType == VietnameseGameType.SAM_LOC && remaining.size == 1) " ⚠️ Báo 1!" else ""
        val baoOneEn = if (state.gameType == VietnameseGameType.SAM_LOC && remaining.size == 1) " ⚠️ 1 card left!" else ""
        val bombVi = if (wasBomb) " 💥 Chặt Heo!" else ""
        val bombEn = if (wasBomb) " 💥 Bomb!" else ""

        return state.copy(
            players = updatedPlayers,
            currentTurnIndex = nextIdx,
            lastPlayerIndex = state.currentTurnIndex,
            lastComboCards = sortedPlay,
            turnCount = state.turnCount + 1,
            threeSpadeRequired = false,
            statusLogVi = "${player.name} đánh $cardText$bombVi$baoOneVi",
            statusLogEn = "${player.name} played $cardText$bombEn$baoOneEn",
        )
    }

    fun passTurn(state: GameTableState): GameTableState {
        if (state.winnerUid != null || state.lastComboCards.isEmpty()) return state
        val player = state.players[state.currentTurnIndex]
        val updatedPlayers = state.players.mapIndexed { idx, p ->
            if (idx == state.currentTurnIndex) p.copy(passedThisRound = true)
            else p
        }

        // Count active players who haven't finished and haven't passed this round
        val activeUnpassed = updatedPlayers.indices.filter { idx ->
            val p = updatedPlayers[idx]
            p.finishRank == 0 && !p.passedThisRound
        }
        val lastPlayerStillInGame = state.lastPlayerIndex?.let { updatedPlayers.getOrNull(it)?.finishRank == 0 } == true

        val shouldStartNewRound = if (lastPlayerStillInGame) {
            activeUnpassed.size <= 1
        } else {
            // Previous leader already finished (hưởng sái) -> new round begins once all others pass or only 1 active left
            activeUnpassed.isEmpty() || (activeUnpassed.size == 1 && updatedPlayers.count { it.finishRank == 0 } > 1)
        }

        if (shouldStartNewRound) {
            val rawLeaderIdx = if (lastPlayerStillInGame) {
                state.lastPlayerIndex!!
            } else {
                // Hưởng sái: next non-finished player after the finisher leads new round
                nextUnfinishedPlayerIndex(updatedPlayers, state.lastPlayerIndex ?: state.currentTurnIndex)
            }
            val resetPlayers = updatedPlayers.map { p ->
                if (p.finishRank == 0) p.copy(passedThisRound = false) else p
            }
            val leader = resetPlayers[rawLeaderIdx]
            return state.copy(
                players = resetPlayers,
                currentTurnIndex = rawLeaderIdx,
                lastPlayerIndex = null,
                lastComboCards = emptyList(),
                roundNumber = state.roundNumber + 1,
                turnCount = state.turnCount + 1,
                statusLogVi = "${player.name} bỏ lượt. ${leader.name} bắt đầu vòng mới!",
                statusLogEn = "${player.name} passed. ${leader.name} leads a new round!",
            )
        }

        val nextIdx = nextActivePlayerIndex(updatedPlayers, state.currentTurnIndex)
        return state.copy(
            players = updatedPlayers,
            currentTurnIndex = nextIdx,
            turnCount = state.turnCount + 1,
            statusLogVi = "${player.name} bỏ lượt.",
            statusLogEn = "${player.name} passed.",
        )
    }

    private fun nextUnfinishedPlayerIndex(players: List<PlayerTableState>, fromIdx: Int): Int {
        val n = players.size
        for (step in 1..n) {
            val candidate = (fromIdx + step) % n
            if (players[candidate].finishRank == 0) return candidate
        }
        return (fromIdx + 1) % n
    }

    private fun nextActivePlayerIndex(players: List<PlayerTableState>, fromIdx: Int): Int {
        val n = players.size
        for (step in 1..n) {
            val candidate = (fromIdx + step) % n
            if (players[candidate].finishRank == 0 && !players[candidate].passedThisRound) return candidate
        }
        return nextUnfinishedPlayerIndex(players, fromIdx)
    }

    fun chooseBotTienLenOrSamMove(state: GameTableState): List<PlayingCard>? {
        val hand = state.players[state.currentTurnIndex].hand.sorted()
        if (hand.isEmpty()) return null
        val table = state.lastComboCards
        val gameType = state.gameType
        val mustThreeSpade = gameType == VietnameseGameType.TIEN_LEN_MN &&
            state.threeSpadeRequired && state.turnCount == 0

        val candidates = generateCandidateCombos(hand, gameType)
            .filter { canBeat(it, table, gameType, hand.size - it.size, mustThreeSpade) }

        if (candidates.isEmpty()) return null

        val nextActiveIdx = nextActivePlayerIndex(state.players, state.currentTurnIndex)
        val nextHasOneCard = gameType == VietnameseGameType.SAM_LOC &&
            state.players[nextActiveIdx].hand.size == 1 &&
            state.difficulty != BotDifficulty.EASY

        if (nextHasOneCard && (table.isEmpty() || table.size == 1)) {
            val nonSingle = candidates.filter { it.size > 1 }
            if (table.isEmpty() && nonSingle.isNotEmpty()) {
                return nonSingle.maxByOrNull { it.size }
            }
            val singles = candidates.filter { it.size == 1 }
            if (singles.isNotEmpty()) {
                return singles.maxByOrNull { it.first().rank.tienLenPower }
            }
        }

        return when (state.difficulty) {
            BotDifficulty.EASY -> {
                candidates.minByOrNull { detectCombo(it, gameType).highCard.tienLenScore }
            }
            BotDifficulty.MEDIUM -> {
                if (table.isEmpty()) {
                    candidates.filter { it.none { c -> c.rank == Rank.R2 } }
                        .maxWithOrNull(compareBy<List<PlayingCard>> { it.size }.thenBy { -it.last().tienLenScore })
                        ?: candidates.first()
                } else {
                    candidates.minByOrNull { detectCombo(it, gameType).highCard.tienLenScore }
                }
            }
            BotDifficulty.HARD -> {
                val minOpponentCards = state.players
                    .filterIndexed { idx, p -> idx != state.currentTurnIndex && p.finishRank == 0 }
                    .minOfOrNull { it.hand.size } ?: 13
                if (table.isEmpty()) {
                    val nonTwo = candidates.filter { it.none { c -> c.rank == Rank.R2 } }
                    if (minOpponentCards <= 3 && nonTwo.isNotEmpty()) {
                        nonTwo.maxByOrNull { it.size * 100 + it.last().tienLenScore }
                    } else {
                        nonTwo.maxWithOrNull(compareBy<List<PlayingCard>> { it.size }.thenBy { -it.last().tienLenScore })
                            ?: candidates.minByOrNull { it.last().tienLenScore }
                    }
                } else {
                    val nonTwo = candidates.filter { it.none { c -> c.rank == Rank.R2 } }
                    if (nonTwo.isNotEmpty()) {
                        nonTwo.minByOrNull { it.last().tienLenScore }
                    } else if (minOpponentCards <= 5 || hand.size <= 4) {
                        candidates.minByOrNull { it.last().tienLenScore }
                    } else {
                        null
                    }
                }
            }
        }
    }

    private fun generateCandidateCombos(hand: List<PlayingCard>, gameType: VietnameseGameType): List<List<PlayingCard>> {
        val result = mutableListOf<List<PlayingCard>>()
        hand.forEach { result.add(listOf(it)) }
        val byRank = hand.groupBy { it.rank }
        byRank.values.forEach { group ->
            if (group.size >= 2) result.add(group.take(2))
            if (group.size >= 3) result.add(group.take(3))
            if (group.size == 4) result.add(group)
        }
        val uniqueRanks = hand.filter { it.rank != Rank.R2 }
            .groupBy { it.rank }
            .entries
            .sortedBy { it.key.tienLenPower }
        for (start in uniqueRanks.indices) {
            val seq = mutableListOf(uniqueRanks[start].value.first())
            var prevPower = uniqueRanks[start].key.tienLenPower
            for (next in (start + 1) until uniqueRanks.size) {
                val curPower = uniqueRanks[next].key.tienLenPower
                if (curPower == prevPower + 1) {
                    seq.add(uniqueRanks[next].value.first())
                    prevPower = curPower
                    if (seq.size >= 3) {
                        result.add(seq.toList())
                    }
                } else break
            }
        }
        if (gameType == VietnameseGameType.SAM_LOC && hand.any { it.rank == Rank.R2 }) {
            val lowRanks = hand.groupBy { it.rank }
                .entries
                .sortedBy { phomSeqRank(it.key) }
            for (start in lowRanks.indices) {
                val seq = mutableListOf(lowRanks[start].value.first())
                var prevPower = phomSeqRank(lowRanks[start].key)
                for (next in (start + 1) until lowRanks.size) {
                    val curPower = phomSeqRank(lowRanks[next].key)
                    if (curPower == prevPower + 1) {
                        seq.add(lowRanks[next].value.first())
                        prevPower = curPower
                        if (seq.size >= 3 && seq.any { it.rank == Rank.R2 }) {
                            result.add(seq.toList())
                        }
                    } else break
                }
            }
        }
        val pairRanks = byRank.filter { it.key != Rank.R2 && it.value.size >= 2 }
            .entries.sortedBy { it.key.tienLenPower }
        for (i in 0..(pairRanks.size - 3)) {
            val p0 = pairRanks[i].key.tienLenPower
            val p1 = pairRanks[i + 1].key.tienLenPower
            val p2 = pairRanks[i + 2].key.tienLenPower
            if (p1 == p0 + 1 && p2 == p1 + 1) {
                val threePairs = pairRanks[i].value.take(2) +
                    pairRanks[i + 1].value.take(2) +
                    pairRanks[i + 2].value.take(2)
                result.add(threePairs)
                if (i + 3 < pairRanks.size && pairRanks[i + 3].key.tienLenPower == p2 + 1) {
                    result.add(threePairs + pairRanks[i + 3].value.take(2))
                }
            }
        }
        return result.filter { detectCombo(it, gameType).type != ComboType.INVALID }
    }

    // --- PHỎM (TÁ LẢ): ĂN BÀI, BỐC NỌC, HẠ PHỎM, GỬI BÀI & PHÂN HẠNG NHẤT-NHÌ-BA-BÉT ---

    fun isValidPhomMeld(cards: List<PlayingCard>): Boolean {
        if (cards.size < 3) return false
        val unique = cards.distinctBy { it.id }
        if (unique.size != cards.size) return false
        if (unique.all { it.rank == unique[0].rank }) return unique.size in 3..4
        if (unique.all { it.suit == unique[0].suit }) {
            val sorted = unique.sortedBy { phomSeqRank(it.rank) }
            return isConsecutive(sorted.map { phomSeqRank(it.rank) })
        }
        return false
    }

    fun sortPhomMeld(cards: List<PlayingCard>): List<PlayingCard> {
        return if (cards.all { it.suit == cards.firstOrNull()?.suit }) {
            cards.sortedBy { phomSeqRank(it.rank) }
        } else {
            cards.sorted()
        }
    }

    fun canAttachCardToMeld(meldCards: List<PlayingCard>, card: PlayingCard): Boolean {
        if (card in meldCards) return false
        return isValidPhomMeld(meldCards + card)
    }

    fun canEatTopDiscardInPhom(state: GameTableState): Boolean {
        if (state.gameType != VietnameseGameType.PHOM || state.phomPhase != "DRAW") return false
        val topCard = state.discardPile.lastOrNull() ?: return false
        val hand = state.players[state.currentTurnIndex].hand
        val combined = hand + topCard
        val melds = findBestPhomMelds(combined).first
        return melds.any { meld -> topCard in meld }
    }

    fun drawCardInPhom(state: GameTableState, eatDiscard: Boolean): GameTableState {
        if (state.gameType != VietnameseGameType.PHOM || state.phomPhase != "DRAW" || state.winnerUid != null) {
            return state
        }
        val player = state.players[state.currentTurnIndex]
        if (eatDiscard && canEatTopDiscardInPhom(state)) {
            val eaten = state.discardPile.last()
            val newDiscard = state.discardPile.dropLast(1)
            val newHand = player.hand + eaten
            val updatedPlayers = state.players.mapIndexed { idx, p ->
                if (idx == state.currentTurnIndex) {
                    p.copy(hand = newHand, eatenCards = p.eatenCards + eaten)
                } else p
            }
            return state.copy(
                players = updatedPlayers,
                discardPile = newDiscard,
                phomPhase = "DISCARD",
                statusLogVi = "${player.name} ăn ${eaten.rank.label}${eaten.suit.symbol}!",
                statusLogEn = "${player.name} claimed ${eaten.rank.label}${eaten.suit.symbol}!",
            )
        }

        if (state.deck.isEmpty()) {
            return finalizePhomMatch(state)
        }
        val drawn = state.deck.first()
        val newDeck = state.deck.drop(1)
        val newHand = player.hand + drawn
        val updatedPlayers = state.players.mapIndexed { idx, p ->
            if (idx == state.currentTurnIndex) p.copy(hand = newHand) else p
        }
        return state.copy(
            players = updatedPlayers,
            deck = newDeck,
            phomPhase = "DISCARD",
            statusLogVi = "${player.name} bốc 1 lá từ nọc.",
            statusLogEn = "${player.name} drew a card from deck.",
        )
    }

    fun layPhomMelds(
        state: GameTableState,
        uid: String,
        selectedCards: List<PlayingCard> = emptyList(),
    ): GameTableState {
        if (state.gameType != VietnameseGameType.PHOM || state.winnerUid != null) return state
        val playerIdx = state.players.indexOfFirst { it.uid == uid }
        if (playerIdx < 0 || playerIdx != state.currentTurnIndex || state.phomPhase != "DISCARD") return state
        val player = state.players[playerIdx]
        if (player.finishRank > 0) return state

        val meldsToLay: List<List<PlayingCard>> = if (selectedCards.isNotEmpty()) {
            if (!player.hand.containsAll(selectedCards) || !isValidPhomMeld(selectedCards)) {
                return state
            }
            listOf(sortPhomMeld(selectedCards))
        } else {
            val (found, _) = findBestPhomMelds(player.hand)
            if (found.isEmpty()) return state
            found.map { sortPhomMeld(it) }
        }

        val laidCards = meldsToLay.flatten()
        val remainingHand = player.hand.toMutableList().apply { removeAll(laidCards) }
        if (state.roundNumber < 4 && remainingHand.size > 1) {
            return state
        }

        val baseIndex = state.laidMelds.size
        val newLaid = meldsToLay.mapIndexed { idx, cards ->
            LaidMeld(
                id = "meld_${player.uid}_${state.turnCount}_${baseIndex + idx}",
                ownerUid = player.uid,
                ownerName = player.name,
                cards = cards,
            )
        }

        val updatedLaidMelds = state.laidMelds + newLaid

        if (remainingHand.isEmpty()) {
            val newFinishRank = state.finishOrderUids.size + 1
            val updatedOrder = state.finishOrderUids + player.uid
            val updatedPlayers = state.players.mapIndexed { idx, p ->
                if (idx == playerIdx) {
                    p.copy(
                        hand = emptyList(),
                        melds = p.melds + meldsToLay,
                        hasLaidDown = true,
                        score = 0,
                        finishRank = newFinishRank,
                    )
                } else p
            }
            val stillPlaying = updatedPlayers.filter { it.finishRank == 0 }
            if (stillPlaying.size <= 1) {
                return finalizePhomMatch(
                    state.copy(
                        players = updatedPlayers,
                        laidMelds = updatedLaidMelds,
                        finishOrderUids = updatedOrder,
                    )
                )
            }
            val nextIdx = nextUnfinishedPlayerIndex(updatedPlayers, playerIdx)
            val nextRound = if (nextIdx <= playerIdx) state.roundNumber + 1 else state.roundNumber
            val advancedState = state.copy(
                players = updatedPlayers,
                laidMelds = updatedLaidMelds,
                currentTurnIndex = nextIdx,
                phomPhase = "DRAW",
                roundNumber = nextRound,
                turnCount = state.turnCount + 1,
                finishOrderUids = updatedOrder,
                statusLogVi = "🏅 ${player.name} Ù (${rankTitleVi(newFinishRank, updatedPlayers.size)})! Các nhà còn lại chơi tiếp tính Nhì-Ba-Bét.",
                statusLogEn = "🏅 ${player.name} achieved U (${rankTitleEn(newFinishRank, updatedPlayers.size)})! Others play on for remaining ranks.",
            )
            return if (nextRound > 4 || advancedState.deck.isEmpty()) finalizePhomMatch(advancedState) else advancedState
        }

        val updatedPlayers = state.players.mapIndexed { idx, p ->
            if (idx == playerIdx) {
                p.copy(
                    hand = remainingHand,
                    melds = p.melds + meldsToLay,
                    hasLaidDown = true,
                    score = remainingHand.sumOf { it.rank.phomValue },
                )
            } else p
        }

        return state.copy(
            players = updatedPlayers,
            laidMelds = updatedLaidMelds,
            statusLogVi = "${player.name} hạ ${meldsToLay.size} phỏm xuống bàn.",
            statusLogEn = "${player.name} laid down ${meldsToLay.size} meld(s).",
        )
    }

    fun attachCardsToMeld(
        state: GameTableState,
        uid: String,
        meldId: String,
        cardsToAttach: List<PlayingCard>,
    ): GameTableState {
        if (state.gameType != VietnameseGameType.PHOM || state.winnerUid != null) return state
        val playerIdx = state.players.indexOfFirst { it.uid == uid }
        if (playerIdx < 0 || playerIdx != state.currentTurnIndex || state.phomPhase != "DISCARD") return state
        val player = state.players[playerIdx]
        if (player.finishRank > 0) return state
        if (cardsToAttach.isEmpty() || !player.hand.containsAll(cardsToAttach)) return state

        val targetMeld = state.laidMelds.firstOrNull { it.id == meldId } ?: return state
        var workingCards = targetMeld.cards.toList()
        val remainingToTry = cardsToAttach.toMutableList()
        val attached = mutableListOf<PlayingCard>()

        var progress = true
        while (progress && remainingToTry.isNotEmpty()) {
            progress = false
            val match = remainingToTry.firstOrNull { canAttachCardToMeld(workingCards, it) }
            if (match != null) {
                workingCards = sortPhomMeld(workingCards + match)
                remainingToTry.remove(match)
                attached.add(match)
                progress = true
            }
        }

        if (attached.isEmpty() || remainingToTry.isNotEmpty()) return state

        val newHand = player.hand.toMutableList().apply { removeAll(attached) }
        val updatedLaid = state.laidMelds.map { m ->
            if (m.id == meldId) m.copy(cards = workingCards) else m
        }
        val attachedText = attached.joinToString(" ") { "${it.rank.label}${it.suit.symbol}" }

        if (newHand.isEmpty()) {
            val newFinishRank = state.finishOrderUids.size + 1
            val updatedOrder = state.finishOrderUids + player.uid
            val updatedPlayers = state.players.mapIndexed { idx, p ->
                if (idx == playerIdx) {
                    p.copy(hand = emptyList(), hasLaidDown = true, score = 0, finishRank = newFinishRank)
                } else p
            }
            val stillPlaying = updatedPlayers.filter { it.finishRank == 0 }
            if (stillPlaying.size <= 1) {
                return finalizePhomMatch(
                    state.copy(
                        players = updatedPlayers,
                        laidMelds = updatedLaid,
                        finishOrderUids = updatedOrder,
                    )
                )
            }
            val nextIdx = nextUnfinishedPlayerIndex(updatedPlayers, playerIdx)
            val nextRound = if (nextIdx <= playerIdx) state.roundNumber + 1 else state.roundNumber
            val advancedState = state.copy(
                players = updatedPlayers,
                laidMelds = updatedLaid,
                currentTurnIndex = nextIdx,
                phomPhase = "DRAW",
                roundNumber = nextRound,
                turnCount = state.turnCount + 1,
                finishOrderUids = updatedOrder,
                statusLogVi = "🏅 ${player.name} gửi $attachedText và về ${rankTitleVi(newFinishRank, updatedPlayers.size)}! Tiếp tục phân hạng còn lại.",
                statusLogEn = "🏅 ${player.name} attached $attachedText for ${rankTitleEn(newFinishRank, updatedPlayers.size)}! Continuing for remaining ranks.",
            )
            return if (nextRound > 4 || advancedState.deck.isEmpty()) finalizePhomMatch(advancedState) else advancedState
        }

        val updatedPlayers = state.players.mapIndexed { idx, p ->
            if (idx == playerIdx) {
                p.copy(
                    hand = newHand,
                    hasLaidDown = true,
                    score = newHand.sumOf { it.rank.phomValue },
                )
            } else p
        }

        return state.copy(
            players = updatedPlayers,
            laidMelds = updatedLaid,
            statusLogVi = "${player.name} gửi $attachedText vào phỏm của ${targetMeld.ownerName}.",
            statusLogEn = "${player.name} attached $attachedText to ${targetMeld.ownerName}'s meld.",
        )
    }

    fun discardCardInPhom(state: GameTableState, card: PlayingCard): GameTableState {
        if (state.gameType != VietnameseGameType.PHOM || state.phomPhase != "DISCARD" || state.winnerUid != null) {
            return state
        }
        val player = state.players[state.currentTurnIndex]
        if (player.finishRank > 0 || card !in player.hand) return state

        val newHand = player.hand.filterNot { it == card }
        val (handMelds, deadwood) = findBestPhomMelds(newHand)
        val hasAnyMeld = player.hasLaidDown || player.melds.isNotEmpty() || handMelds.isNotEmpty()
        val deadwoodScore = deadwood.sumOf { it.rank.phomValue }

        val updatedPlayers = state.players.mapIndexed { idx, p ->
            if (idx == state.currentTurnIndex) {
                p.copy(hand = newHand, melds = p.melds.ifEmpty { handMelds }, score = deadwoodScore)
            } else p
        }

        val newDiscard = state.discardPile + card

        // Player achieved Ù (0 deadwood and has melds) -> finishes at next available rank and continues for remaining ranks!
        if (deadwood.isEmpty() && hasAnyMeld) {
            val extraLaid = handMelds.mapIndexed { i, m ->
                LaidMeld("meld_${player.uid}_u_${state.turnCount}_$i", player.uid, player.name, sortPhomMeld(m))
            }
            val newFinishRank = state.finishOrderUids.size + 1
            val updatedOrder = state.finishOrderUids + player.uid
            val finishedPlayers = updatedPlayers.mapIndexed { idx, p ->
                if (idx == state.currentTurnIndex) {
                    p.copy(hand = emptyList(), hasLaidDown = true, score = 0, finishRank = newFinishRank)
                } else p
            }
            val stillPlaying = finishedPlayers.filter { it.finishRank == 0 }
            if (stillPlaying.size <= 1) {
                return finalizePhomMatch(
                    state.copy(
                        players = finishedPlayers,
                        laidMelds = state.laidMelds + extraLaid,
                        discardPile = newDiscard,
                        finishOrderUids = updatedOrder,
                    )
                )
            }
            val nextIdx = nextUnfinishedPlayerIndex(finishedPlayers, state.currentTurnIndex)
            val nextRound = if (nextIdx <= state.currentTurnIndex) state.roundNumber + 1 else state.roundNumber
            val advancedState = state.copy(
                players = finishedPlayers,
                laidMelds = state.laidMelds + extraLaid,
                currentTurnIndex = nextIdx,
                discardPile = newDiscard,
                phomPhase = "DRAW",
                roundNumber = nextRound,
                turnCount = state.turnCount + 1,
                finishOrderUids = updatedOrder,
                statusLogVi = "🏅 ${player.name} Ù (${rankTitleVi(newFinishRank, finishedPlayers.size)})! Tiếp tục phân hạng còn lại.",
                statusLogEn = "🏅 ${player.name} achieved U (${rankTitleEn(newFinishRank, finishedPlayers.size)})! Play continues for remaining places.",
            )
            return if (nextRound > 4 || advancedState.deck.isEmpty()) finalizePhomMatch(advancedState) else advancedState
        }

        val nextIdx = nextUnfinishedPlayerIndex(updatedPlayers, state.currentTurnIndex)
        val nextRound = if (nextIdx <= state.currentTurnIndex) state.roundNumber + 1 else state.roundNumber
        val nextState = state.copy(
            players = updatedPlayers,
            currentTurnIndex = nextIdx,
            discardPile = newDiscard,
            phomPhase = "DRAW",
            roundNumber = nextRound,
            turnCount = state.turnCount + 1,
            statusLogVi = "${player.name} đánh ${card.rank.label}${card.suit.symbol}.",
            statusLogEn = "${player.name} discarded ${card.rank.label}${card.suit.symbol}.",
        )

        if (nextRound > 4 || nextState.deck.isEmpty()) {
            return finalizePhomMatch(nextState)
        }
        return nextState
    }

    private fun finalizePhomMatch(state: GameTableState): GameTableState {
        val allLaid = state.laidMelds.toMutableList()
        val evaluated = state.players.map { p ->
            if (p.finishRank > 0) {
                p
            } else {
                val (handMelds, deadwood) = findBestPhomMelds(p.hand)
                val combinedMelds = p.melds + handMelds
                handMelds.forEachIndexed { i, m ->
                    allLaid.add(
                        LaidMeld(
                            id = "meld_${p.uid}_final_$i",
                            ownerUid = p.uid,
                            ownerName = p.name,
                            cards = sortPhomMeld(m),
                        )
                    )
                }
                val remainingAfterMelds = if (handMelds.isNotEmpty()) deadwood else p.hand
                val hasMeld = p.hasLaidDown || combinedMelds.isNotEmpty()
                val rawScore = if (!hasMeld) 999 else remainingAfterMelds.sumOf { it.rank.phomValue }
                p.copy(hand = remainingAfterMelds, melds = combinedMelds, hasLaidDown = hasMeld, score = rawScore)
            }
        }

        val alreadyOrdered = state.finishOrderUids.filter { uid -> evaluated.any { it.uid == uid } }
        val remainingSorted = evaluated.filter { it.uid !in alreadyOrdered }
            .sortedBy { it.score }
            .map { it.uid }
        val finalOrder = alreadyOrdered + remainingSorted
        val rankedPlayers = evaluated.map { p ->
            p.copy(finishRank = finalOrder.indexOf(p.uid) + 1)
        }
        val winner = rankedPlayers.first { it.uid == finalOrder.first() }
        val podiumVi = finalOrder.mapIndexed { i, uid ->
            val p = rankedPlayers.first { it.uid == uid }
            val ptsText = if (p.score >= 999) "Móm" else "${p.score}đ"
            "${rankTitleVi(i + 1, rankedPlayers.size)}: ${p.name} ($ptsText)"
        }.joinToString(" • ")
        val podiumEn = finalOrder.mapIndexed { i, uid ->
            val p = rankedPlayers.first { it.uid == uid }
            val ptsText = if (p.score >= 999) "Mom" else "${p.score}pts"
            "${rankTitleEn(i + 1, rankedPlayers.size)}: ${p.name} ($ptsText)"
        }.joinToString(" • ")

        return state.copy(
            players = rankedPlayers,
            laidMelds = allLaid,
            winnerUid = winner.uid,
            finishOrderUids = finalOrder,
            summaryNoteVi = podiumVi,
            summaryNoteEn = podiumEn,
            statusLogVi = "Hạ phỏm! $podiumVi",
            statusLogEn = "Showdown! $podiumEn",
        )
    }

    fun executeBotPhomPlayPhase(state: GameTableState): GameTableState {
        if (state.gameType != VietnameseGameType.PHOM || state.phomPhase != "DISCARD" || state.winnerUid != null) {
            return state
        }
        var working = state
        val botUid = working.players[working.currentTurnIndex].uid
        if (working.roundNumber >= 4) {
            working = layPhomMelds(working, botUid)
            if (working.winnerUid != null || working.players.firstOrNull { it.uid == botUid }?.finishRank != 0) {
                return working
            }

            var attachedAny = true
            while (attachedAny && working.winnerUid == null && working.players.firstOrNull { it.uid == botUid }?.finishRank == 0) {
                attachedAny = false
                val hand = working.players[working.currentTurnIndex].hand
                for (meld in working.laidMelds) {
                    val match = hand.firstOrNull { canAttachCardToMeld(meld.cards, it) }
                    if (match != null) {
                        working = attachCardsToMeld(working, botUid, meld.id, listOf(match))
                        attachedAny = true
                        break
                    }
                }
            }
            if (working.winnerUid != null || working.players.firstOrNull { it.uid == botUid }?.finishRank != 0) {
                return working
            }
        }

        val cardToDiscard = chooseBotPhomDiscard(working)
        return discardCardInPhom(working, cardToDiscard)
    }

    fun chooseBotPhomDiscard(state: GameTableState): PlayingCard {
        val hand = state.players[state.currentTurnIndex].hand
        val (_, deadwood) = findBestPhomMelds(hand)
        val pool = if (deadwood.isNotEmpty()) deadwood else hand
        return when (state.difficulty) {
            BotDifficulty.EASY -> pool.first()
            BotDifficulty.MEDIUM, BotDifficulty.HARD -> {
                pool.maxByOrNull { card ->
                    val nearNeighbors = pool.count { other ->
                        other != card && (other.rank == card.rank ||
                            (other.suit == card.suit && kotlin.math.abs(phomSeqRank(other.rank) - phomSeqRank(card.rank)) <= 2))
                    }
                    card.rank.phomValue * 10 - nearNeighbors * 25
                } ?: pool.last()
            }
        }
    }

    fun findBestPhomMelds(hand: List<PlayingCard>): Pair<List<List<PlayingCard>>, List<PlayingCard>> {
        val remaining = hand.toMutableList()
        val melds = mutableListOf<List<PlayingCard>>()

        val byRank = remaining.groupBy { it.rank }
        for ((_, group) in byRank) {
            if (group.size >= 3) {
                melds.add(group.toList())
                remaining.removeAll(group)
            }
        }

        for (suit in Suit.entries) {
            val suited = remaining.filter { it.suit == suit }.sortedBy { phomSeqRank(it.rank) }
            if (suited.size >= 3) {
                var idx = 0
                while (idx < suited.size) {
                    val run = mutableListOf(suited[idx])
                    var j = idx + 1
                    while (j < suited.size && phomSeqRank(suited[j].rank) == phomSeqRank(run.last().rank) + 1) {
                        run.add(suited[j])
                        j++
                    }
                    if (run.size >= 3) {
                        melds.add(run)
                        remaining.removeAll(run)
                        idx = j
                    } else {
                        idx++
                    }
                }
            }
        }

        return melds to remaining.sorted()
    }

    private fun phomSeqRank(rank: Rank): Int = when (rank) {
        Rank.RA -> 1
        Rank.R2 -> 2
        else -> rank.tienLenPower
    }

    // --- FIRESTORE SERIALIZATION FOR ONLINE MULTIPLAYER ---

    fun toFirestoreMap(state: GameTableState): Map<String, Any> {
        val playerMaps = state.players.map { p ->
            mapOf(
                "uid" to p.uid,
                "name" to p.name,
                "avatarId" to p.avatarId,
                "bot" to p.bot,
                "hand" to p.hand.map { it.toToken() },
                "passed" to p.passedThisRound,
                "score" to p.score,
                "hasLaidDown" to p.hasLaidDown,
                "declaredSam" to p.declaredSam,
                "finishRank" to p.finishRank,
            )
        }
        val laidMaps = state.laidMelds.map { m ->
            mapOf(
                "id" to m.id,
                "ownerUid" to m.ownerUid,
                "ownerName" to m.ownerName,
                "cards" to m.cards.map { it.toToken() },
            )
        }
        return mapOf(
            "gameType" to state.gameType.code,
            "difficulty" to state.difficulty.code,
            "players" to playerMaps,
            "currentTurnIndex" to state.currentTurnIndex,
            "lastPlayerIndex" to (state.lastPlayerIndex ?: -1),
            "lastComboCards" to state.lastComboCards.map { it.toToken() },
            "deck" to state.deck.map { it.toToken() },
            "discardPile" to state.discardPile.map { it.toToken() },
            "phomPhase" to state.phomPhase,
            "roundNumber" to state.roundNumber,
            "turnCount" to state.turnCount,
            "winnerUid" to (state.winnerUid ?: ""),
            "summaryNoteVi" to state.summaryNoteVi,
            "summaryNoteEn" to state.summaryNoteEn,
            "statusLogVi" to state.statusLogVi,
            "statusLogEn" to state.statusLogEn,
            "laidMelds" to laidMaps,
            "samDeclarerUid" to (state.samDeclarerUid ?: ""),
            "threeSpadeRequired" to state.threeSpadeRequired,
            "baCayDealerUid" to (state.baCayDealerUid ?: ""),
            "finishOrderUids" to state.finishOrderUids,
        )
    }

    fun fromFirestoreMap(raw: Map<String, Any>?): GameTableState? {
        if (raw == null) return null
        val gameType = VietnameseGameType.fromCode(raw["gameType"] as? String)
        val difficulty = BotDifficulty.fromCode(raw["difficulty"] as? String)
        val rawPlayers = (raw["players"] as? List<*>)?.mapNotNull { entry ->
            val m = entry as? Map<*, *> ?: return@mapNotNull null
            val uid = m["uid"] as? String ?: return@mapNotNull null
            val handTokens = (m["hand"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            val hand = handTokens.mapNotNull { PlayingCard.fromToken(it) }
            val melds = if (gameType == VietnameseGameType.PHOM) findBestPhomMelds(hand).first else emptyList()
            PlayerTableState(
                uid = uid,
                name = m["name"] as? String ?: "Player",
                avatarId = m["avatarId"] as? String ?: "lac_hong",
                bot = m["bot"] as? Boolean ?: false,
                hand = hand,
                passedThisRound = m["passed"] as? Boolean ?: false,
                melds = melds,
                score = (m["score"] as? Number)?.toInt() ?: 0,
                hasLaidDown = m["hasLaidDown"] as? Boolean ?: false,
                declaredSam = m["declaredSam"] as? Boolean ?: false,
                finishRank = (m["finishRank"] as? Number)?.toInt() ?: 0,
            )
        } ?: return null

        if (rawPlayers.isEmpty()) return null
        val lastPlayerRaw = (raw["lastPlayerIndex"] as? Number)?.toInt() ?: -1
        val winnerRaw = raw["winnerUid"] as? String ?: ""
        val samRaw = raw["samDeclarerUid"] as? String ?: ""
        val dealerRaw = raw["baCayDealerUid"] as? String ?: ""
        val finishOrder = ((raw["finishOrderUids"] as? List<*>)?.mapNotNull { it as? String }) ?: emptyList()

        val laidMelds = (raw["laidMelds"] as? List<*>)?.mapNotNull { entry ->
            val m = entry as? Map<*, *> ?: return@mapNotNull null
            val id = m["id"] as? String ?: return@mapNotNull null
            val ownerUid = m["ownerUid"] as? String ?: ""
            val ownerName = m["ownerName"] as? String ?: ""
            val cards = ((m["cards"] as? List<*>)?.mapNotNull { PlayingCard.fromToken(it as? String ?: "") }) ?: emptyList()
            if (cards.isEmpty()) null else LaidMeld(id, ownerUid, ownerName, cards)
        } ?: emptyList()

        return GameTableState(
            gameType = gameType,
            difficulty = difficulty,
            isOnline = true,
            players = rawPlayers,
            currentTurnIndex = ((raw["currentTurnIndex"] as? Number)?.toInt() ?: 0).coerceIn(0, rawPlayers.lastIndex),
            lastPlayerIndex = if (lastPlayerRaw in rawPlayers.indices) lastPlayerRaw else null,
            lastComboCards = ((raw["lastComboCards"] as? List<*>)?.mapNotNull { PlayingCard.fromToken(it as? String ?: "") }) ?: emptyList(),
            deck = ((raw["deck"] as? List<*>)?.mapNotNull { PlayingCard.fromToken(it as? String ?: "") }) ?: emptyList(),
            discardPile = ((raw["discardPile"] as? List<*>)?.mapNotNull { PlayingCard.fromToken(it as? String ?: "") }) ?: emptyList(),
            phomPhase = raw["phomPhase"] as? String ?: "DRAW",
            roundNumber = (raw["roundNumber"] as? Number)?.toInt() ?: 1,
            turnCount = (raw["turnCount"] as? Number)?.toInt() ?: 0,
            winnerUid = winnerRaw.ifBlank { null },
            summaryNoteVi = raw["summaryNoteVi"] as? String ?: "",
            summaryNoteEn = raw["summaryNoteEn"] as? String ?: "",
            statusLogVi = raw["statusLogVi"] as? String ?: "",
            statusLogEn = raw["statusLogEn"] as? String ?: "",
            laidMelds = laidMelds,
            samDeclarerUid = samRaw.ifBlank { null },
            threeSpadeRequired = raw["threeSpadeRequired"] as? Boolean ?: false,
            baCayDealerUid = dealerRaw.ifBlank { null },
            finishOrderUids = finishOrder,
        )
    }
}
