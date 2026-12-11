package com.example

import com.example.game.GameTableState
import com.example.game.PlayerTableState
import com.example.game.VietnameseCardEngine
import com.example.model.BotDifficulty
import com.example.model.ComboType
import com.example.model.PlayingCard
import com.example.model.Rank
import com.example.model.Suit
import com.example.model.VietnameseGameType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardEngineUnitTest {

    @Test
    fun tienLen_comboDetectionAndBombs() {
        val threeOfSpades = PlayingCard(Rank.R3, Suit.SPADE)
        val fourOfHearts = PlayingCard(Rank.R4, Suit.HEART)
        val fiveOfClubs = PlayingCard(Rank.R5, Suit.CLUB)
        val twoOfHearts = PlayingCard(Rank.R2, Suit.HEART)

        assertEquals(
            ComboType.STRAIGHT,
            VietnameseCardEngine.detectCombo(listOf(threeOfSpades, fourOfHearts, fiveOfClubs), VietnameseGameType.TIEN_LEN_MN).type
        )

        val fourSixes = Suit.entries.map { PlayingCard(Rank.R6, it) }
        assertEquals(
            ComboType.FOUR_OF_A_KIND,
            VietnameseCardEngine.detectCombo(fourSixes, VietnameseGameType.TIEN_LEN_MN).type
        )
        assertTrue(
            VietnameseCardEngine.canBeat(fourSixes, listOf(twoOfHearts), VietnameseGameType.TIEN_LEN_MN, 9)
        )
        // First turn with 3♠ required must reject combo without 3♠
        assertFalse(
            VietnameseCardEngine.canBeat(
                selected = listOf(fourOfHearts),
                tableCards = emptyList(),
                gameType = VietnameseGameType.TIEN_LEN_MN,
                remainingHandCountAfterPlay = 12,
                requireThreeSpade = true,
            )
        )
    }

    @Test
    fun samLoc_allowsLowStraightAndCannotFinishWithTwo() {
        val twoOfSpades = PlayingCard(Rank.R2, Suit.SPADE)
        val aceOfClubs = PlayingCard(Rank.RA, Suit.CLUB)
        val threeOfHearts = PlayingCard(Rank.R3, Suit.HEART)

        assertEquals(
            ComboType.STRAIGHT,
            VietnameseCardEngine.detectCombo(listOf(aceOfClubs, twoOfSpades, threeOfHearts), VietnameseGameType.SAM_LOC).type
        )

        assertFalse(
            VietnameseCardEngine.canBeat(
                selected = listOf(twoOfSpades),
                tableCards = emptyList(),
                gameType = VietnameseGameType.SAM_LOC,
                remainingHandCountAfterPlay = 0,
            )
        )
    }

    @Test
    fun phom_findsMeldsLayDownAndAttachCards() {
        val seats = listOf(
            Triple("u1", "P1", "lac_hong" to false),
            Triple("u2", "P2", "tre_xanh" to true),
        )
        val state = VietnameseCardEngine.createNewMatch(
            VietnameseGameType.PHOM,
            BotDifficulty.MEDIUM,
            isOnline = false,
            seats = seats,
        )
        assertEquals(10, state.players[0].hand.size)
        assertEquals(9, state.players[1].hand.size)

        val meldSeven = listOf(
            PlayingCard(Rank.R7, Suit.SPADE),
            PlayingCard(Rank.R7, Suit.CLUB),
            PlayingCard(Rank.R7, Suit.HEART),
        )
        val fourthSeven = PlayingCard(Rank.R7, Suit.DIAMOND)
        assertTrue(VietnameseCardEngine.canAttachCardToMeld(meldSeven, fourthSeven))

        val seqDiamond = listOf(
            PlayingCard(Rank.R3, Suit.DIAMOND),
            PlayingCard(Rank.R4, Suit.DIAMOND),
            PlayingCard(Rank.R5, Suit.DIAMOND),
        )
        val sixDiamond = PlayingCard(Rank.R6, Suit.DIAMOND)
        assertTrue(VietnameseCardEngine.canAttachCardToMeld(seqDiamond, sixDiamond))

        // Lay meld & attach card in Round 4 with 3 players and deck available
        val customState = GameTableState(
            gameType = VietnameseGameType.PHOM,
            difficulty = BotDifficulty.MEDIUM,
            isOnline = false,
            players = listOf(
                PlayerTableState("u1", "P1", "lac_hong", false, meldSeven + PlayingCard(Rank.R4, Suit.CLUB) + PlayingCard(Rank.RK, Suit.SPADE)),
                PlayerTableState("u2", "P2", "tre_xanh", true, listOf(fourthSeven, PlayingCard(Rank.R9, Suit.CLUB))),
                PlayerTableState("u3", "P3", "hoa_sen", true, listOf(PlayingCard(Rank.R8, Suit.SPADE), PlayingCard(Rank.R10, Suit.HEART))),
            ),
            currentTurnIndex = 0,
            lastPlayerIndex = null,
            lastComboCards = emptyList(),
            deck = listOf(PlayingCard(Rank.RJ, Suit.DIAMOND), PlayingCard(Rank.RQ, Suit.CLUB)),
            discardPile = emptyList(),
            phomPhase = "DISCARD",
            roundNumber = 4,
        )
        val afterLay = VietnameseCardEngine.layPhomMelds(customState, "u1", meldSeven)
        assertEquals(1, afterLay.laidMelds.size)
        val afterDiscard = VietnameseCardEngine.discardCardInPhom(afterLay, PlayingCard(Rank.RK, Suit.SPADE))
        val afterDraw = VietnameseCardEngine.drawCardInPhom(afterDiscard, false)
        val meldId = afterDraw.laidMelds.first().id
        val afterAttach = VietnameseCardEngine.attachCardsToMeld(afterDraw, "u2", meldId, listOf(fourthSeven))
        assertEquals(4, afterAttach.laidMelds.first().cards.size)
    }

    @Test
    fun baCay_sapBeatsTenAndMoveCardWorks() {
        val sap3 = listOf(
            PlayingCard(Rank.R3, Suit.SPADE),
            PlayingCard(Rank.R3, Suit.CLUB),
            PlayingCard(Rank.R3, Suit.HEART),
        )
        val tenPoints = listOf(
            PlayingCard(Rank.R5, Suit.DIAMOND),
            PlayingCard(Rank.R3, Suit.DIAMOND),
            PlayingCard(Rank.R2, Suit.DIAMOND),
        )
        val state = GameTableState(
            gameType = VietnameseGameType.BA_CAY,
            difficulty = BotDifficulty.EASY,
            isOnline = false,
            players = listOf(
                PlayerTableState("u1", "Sap", "lac_hong", false, sap3, score = 9),
                PlayerTableState("u2", "Ten", "hoa_sen", true, tenPoints, score = 10),
            ),
            currentTurnIndex = 0,
            lastPlayerIndex = null,
            lastComboCards = emptyList(),
            deck = emptyList(),
            discardPile = emptyList(),
            phomPhase = "REVEAL",
        )
        val revealed = VietnameseCardEngine.revealBaCay(state)
        assertEquals("u1", revealed.winnerUid)

        val reordered = VietnameseCardEngine.movePlayerCard(state, "u1", sap3[1], -1)
        assertEquals(sap3[1], reordered.players[0].hand[0])

        val dragged = VietnameseCardEngine.reorderPlayerCard(state, "u1", sap3[0].id, 2)
        assertEquals(listOf(sap3[1], sap3[2], sap3[0]), dragged.players[0].hand)
    }

    @Test
    fun holidayEvents_hidesInactiveUpcomingAndExpiredEvents() {
        val marchCalendar = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.MARCH, 15)
        }
        val marchEvents = com.example.model.GameCatalog.currentHolidayEvents(marchCalendar)
        assertTrue(marchEvents.all { it.active })
        assertFalse(marchEvents.any { it.id.startsWith("event_tet_") })
        assertFalse(marchEvents.any { it.id.startsWith("event_winter_") })

        val decCalendar = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 8)
        }
        val decEvents = com.example.model.GameCatalog.currentHolidayEvents(decCalendar)
        assertTrue(decEvents.all { it.active })
        assertTrue(decEvents.any { it.id.startsWith("event_winter_") })
    }

    @Test
    fun rankTier_progressesByPointsIntervals() {
        val ranks = com.example.model.GameCatalog.ranks
        assertEquals(0L, ranks[0].minPoints)
        assertEquals(1000L, ranks[1].minPoints)
        var prevDelta = 0L
        for (i in 2 until ranks.size) {
            val delta = ranks[i].minPoints - ranks[i - 1].minPoints
            assertTrue("Step delta must be >= 500", delta >= 500L)
            assertTrue("Step delta must be non-decreasing", delta >= prevDelta)
            prevDelta = delta
        }

        // Low win rate (7/38) and 0 streak and 960 points stays at Đồng III (Step 1 blocked by 1000 pts)
        val blockedByAll = com.example.model.GameCatalog.rankProgressFor(
            points = 960L,
            wins = 7L,
            totalMatches = 38L,
            winStreak = 0L,
        )
        assertEquals("bronze_3", blockedByAll.currentTier.id)
        assertFalse(blockedByAll.meetsPointsForNext)
        assertFalse(blockedByAll.meetsWinRate)
        assertFalse(blockedByAll.meetsWinStreak)
        assertEquals(1, blockedByAll.activeSequentialStep)

        // Step 1 passed (1200 >= 1000), but Step 2 failed (20% < 30% for Đồng II)
        val belowWinRateMinor = com.example.model.GameCatalog.rankProgressFor(
            points = 1200L,
            wins = 2L,
            totalMatches = 10L,
            winStreak = 0L,
        )
        assertEquals("bronze_3", belowWinRateMinor.currentTier.id)
        assertTrue(belowWinRateMinor.meetsPointsForNext)
        assertFalse(belowWinRateMinor.meetsWinRate)
        assertEquals(2, belowWinRateMinor.activeSequentialStep)

        // Minor rank-up (Đồng III -> Đồng II) only needs Step 1 (1000 pts) + Step 2 (30% win rate), 0 streak is OK
        val minorPromoted = com.example.model.GameCatalog.rankProgressFor(
            points = 1200L,
            wins = 3L,
            totalMatches = 10L,
            winStreak = 0L,
        )
        assertEquals("bronze_2", minorPromoted.currentTier.id)
        assertEquals("bronze_1", minorPromoted.nextTier?.id)
        // Next tier (Đồng I) needs 1500 pts first -> Step 2 remains sequentially locked behind Step 1
        assertFalse(minorPromoted.meetsPointsForNext)
        assertFalse(minorPromoted.meetsWinRate)
        assertEquals(1, minorPromoted.activeSequentialStep)

        // Major rank-up (Đồng I -> Bạc III) requires Step 1 (2100 pts) -> Step 2 (35%) -> Step 3 (streak 3)
        val majorBlockedByStreak = com.example.model.GameCatalog.rankProgressFor(
            points = 2200L,
            wins = 4L,
            totalMatches = 10L,
            winStreak = 2L,
        )
        assertEquals("bronze_1", majorBlockedByStreak.currentTier.id)
        assertEquals("silver_3", majorBlockedByStreak.nextTier?.id)
        assertTrue(majorBlockedByStreak.isNextMajorRank)
        assertTrue(majorBlockedByStreak.meetsPointsForNext)
        assertTrue(majorBlockedByStreak.meetsWinRate)
        assertFalse(majorBlockedByStreak.meetsWinStreak)
        assertEquals(3, majorBlockedByStreak.activeSequentialStep)

        // Meets all 3 criteria -> Bạc I (silver_1 at 3600..4499)
        val silverOne = com.example.model.GameCatalog.rankProgressFor(
            points = 3800L,
            wins = 5L,
            totalMatches = 10L,
            winStreak = 5L,
        )
        assertEquals("silver_1", silverOne.currentTier.id)
        assertEquals("gold_3", silverOne.nextTier?.id)

        val maxRank = com.example.model.GameCatalog.rankProgressFor(
            points = 19000L,
            wins = 6L,
            totalMatches = 10L,
            winStreak = 5L,
        )
        assertEquals("grandmaster", maxRank.currentTier.id)
        assertEquals(null, maxRank.nextTier)
        assertEquals(1f, maxRank.progress, 0.001f)
    }

    @Test
    fun rankUpMissions_listsAllExplicitStepMissionsWithSequentialHints() {
        val missions = com.example.model.GameCatalog.rankUpMissions()
        assertEquals(com.example.model.GameCatalog.ranks.size - 1, missions.size)
        assertEquals(14, missions.size)

        val firstMinor = missions.first()
        assertEquals("rank_up_bronze_2", firstMinor.id)
        assertEquals("Thăng cấp từ Đồng III lên Đồng II", firstMinor.titleVi())
        assertEquals(50L, firstMinor.rewardPoints)
        assertFalse(firstMinor.isMajor)
        assertTrue(firstMinor.descVi().contains("1. Đạt 1000 điểm"))
        assertTrue(firstMinor.descVi().contains("2. Tỉ lệ thắng ≥ 30%"))
        assertFalse(firstMinor.descVi().contains("3."))

        val firstMajor = missions.first { it.id == "rank_up_silver_3" }
        assertEquals("Thăng cấp từ Đồng I lên Bạc III", firstMajor.titleVi())
        assertEquals(100L, firstMajor.rewardPoints)
        assertTrue(firstMajor.isMajor)
        assertTrue(firstMajor.descVi().contains("1. Đạt 2100 điểm"))
        assertTrue(firstMajor.descVi().contains("2. Tỉ lệ thắng ≥ 35%"))
        assertTrue(firstMajor.descVi().contains("3. Thắng liên tiếp ≥ 3 trận"))

        val majorMissions = missions.filter { it.isMajor }
        assertEquals(listOf(3L, 3L, 4L, 4L, 5L, 5L), majorMissions.map { it.toTier.requiredWinStreak })
        assertTrue(missions.all { it.toTier.requiredWinRatePercent in 30..50 && it.toTier.requiredWinRatePercent % 5 == 0 })
    }

    @Test
    fun dailyMissions_orderedByIncreasingDifficulty() {
        val missions = com.example.model.GameCatalog.dailyMissions
        assertEquals(8, missions.size)
        val easy = missions.filter { it.difficultyTier == 1 }
        val medium = missions.filter { it.difficultyTier == 2 }
        val hard = missions.filter { it.difficultyTier == 3 }
        val challenge = missions.filter { it.difficultyTier == 4 }

        assertEquals(3, easy.size)
        assertTrue(easy.all { it.target == 3 && it.rewardPoints == 10L })

        assertEquals(2, medium.size)
        assertTrue(medium.all { it.target == 5 && it.rewardPoints == 20L })

        assertEquals(2, hard.size)
        assertTrue(hard.all { it.target == 10 && it.rewardPoints == 30L })

        assertEquals(1, challenge.size)
        assertTrue(challenge.all { it.target == 20 && it.rewardPoints == 50L })

        assertTrue(missions.all { it.resolvedDescVi().isNotBlank() && it.resolvedDescEn().isNotBlank() })
        for (i in 1 until missions.size) {
            assertTrue(missions[i].difficultyTier >= missions[i - 1].difficultyTier)
        }
    }

    @Test
    fun rankPromotionDelta_countsMinorAndMajorPromotions() {
        // Bronze III (0) -> Bronze II (1): 1 minor promotion (+50)
        val minorStep = com.example.model.GameCatalog.calculateRankPromotionDelta(0, 1)
        assertEquals(1, minorStep.newHighestIdx)
        assertEquals(1, minorStep.minorCount)
        assertEquals(0, minorStep.majorCount)

        // Bronze I (2) -> Silver III (3): 1 major promotion (+100)
        val majorStep = com.example.model.GameCatalog.calculateRankPromotionDelta(2, 3)
        assertEquals(3, majorStep.newHighestIdx)
        assertEquals(0, majorStep.minorCount)
        assertEquals(1, majorStep.majorCount)

        // Bronze III (0) -> Silver III (3): 2 minor (III->II, II->I) + 1 major (I->Silver III)
        val multiStep = com.example.model.GameCatalog.calculateRankPromotionDelta(0, 3)
        assertEquals(3, multiStep.newHighestIdx)
        assertEquals(2, multiStep.minorCount)
        assertEquals(1, multiStep.majorCount)

        // Dropping or staying same does not award again
        val demotion = com.example.model.GameCatalog.calculateRankPromotionDelta(3, 1)
        assertEquals(3, demotion.newHighestIdx)
        assertEquals(0, demotion.minorCount)
        assertEquals(0, demotion.majorCount)
    }

    @Test
    fun globalConfig_overridesMissionsAndRankCriteria() {
        val customMission = com.example.model.DailyMissionDef(
            id = "custom_1",
            titleVi = "Thử thách cuối tuần",
            titleEn = "Weekend Challenge",
            target = 4,
            rewardPoints = 90L,
            metric = "wins",
            difficultyTier = 3,
        )
        val config = com.example.model.GlobalGameConfig(
            minWinRatePercent = 60,
            minWinStreak = 3L,
            rankMinPoints = mapOf("bronze_2" to 1200L),
            customMissions = listOf(com.example.model.GlobalGameConfig.missionToMap(customMission)),
        )
        val effectiveMissions = com.example.model.GameCatalog.effectiveMissions(config)
        assertEquals(9, effectiveMissions.size)
        assertTrue(effectiveMissions.any { it.id == "custom_1" })

        val blocked = com.example.model.GameCatalog.rankProgressFor(
            points = 1100L,
            wins = 6L,
            totalMatches = 10L,
            winStreak = 3L,
            config = config,
        )
        assertEquals("bronze_3", blocked.currentTier.id)

        val promoted = com.example.model.GameCatalog.rankProgressFor(
            points = 1200L,
            wins = 6L,
            totalMatches = 10L,
            winStreak = 3L,
            config = config,
        )
        assertEquals("bronze_2", promoted.currentTier.id)
    }

    @Test
    fun phom_drawAndEatPreservePlayerOrderAndOnlySortWhenRequested() {
        val c1 = PlayingCard(Rank.RK, Suit.SPADE)
        val c2 = PlayingCard(Rank.R3, Suit.HEART)
        val c3 = PlayingCard(Rank.R5, Suit.CLUB)
        val c4 = PlayingCard(Rank.R5, Suit.DIAMOND)
        val eatenCard = PlayingCard(Rank.R5, Suit.SPADE)
        val drawnCard = PlayingCard(Rank.R4, Suit.CLUB)

        // Player has manually arranged hand in custom unsorted order: K♠, 3♥, 5♣, 5♦
        val baseState = GameTableState(
            gameType = VietnameseGameType.PHOM,
            difficulty = BotDifficulty.MEDIUM,
            isOnline = false,
            players = listOf(
                PlayerTableState("u1", "P1", "lac_hong", false, listOf(c1, c2, c3, c4)),
                PlayerTableState("u2", "P2", "tre_xanh", true, listOf(PlayingCard(Rank.R9, Suit.SPADE))),
            ),
            currentTurnIndex = 0,
            lastPlayerIndex = 1,
            lastComboCards = emptyList(),
            deck = listOf(drawnCard),
            discardPile = listOf(eatenCard),
            phomPhase = "DRAW",
            roundNumber = 1,
        )

        // Drawing from deck appends to the end without re-sorting
        val afterDeckDraw = VietnameseCardEngine.drawCardInPhom(baseState, eatDiscard = false)
        assertEquals(listOf(c1, c2, c3, c4, drawnCard), afterDeckDraw.players[0].hand)

        // Eating top discard appends to the end without re-sorting
        val afterEat = VietnameseCardEngine.drawCardInPhom(baseState, eatDiscard = true)
        assertEquals(listOf(c1, c2, c3, c4, eatenCard), afterEat.players[0].hand)

        // Manual sort re-orders hand only when player requests it
        val afterManualSort = VietnameseCardEngine.sortPlayerHand(afterEat, "u1")
        assertEquals(listOf(c3, c4, eatenCard, c2, c1), afterManualSort.players[0].hand)
    }

    @Test
    fun playerCode_isDeterministicAndFormatted() {
        val codeA1 = com.example.model.PublicProfile.playerCodeFor("firebaseUidAlpha123")
        val codeA2 = com.example.model.PublicProfile.playerCodeFor("firebaseUidAlpha123")
        val codeB = com.example.model.PublicProfile.playerCodeFor("firebaseUidBeta456")

        assertEquals(codeA1, codeA2)
        assertTrue(codeA1.startsWith("BV"))
        assertEquals(8, codeA1.length)
        assertTrue(codeA1 != codeB)
    }
}
