package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.AvatarImageStorage
import com.example.i18n.LocalAppStrings
import com.example.model.GameCatalog
import com.example.model.PlayingCard
import com.example.model.VietnameseGameType
import com.example.ui.theme.CardBackDarkDiamond
import com.example.ui.theme.CardBackLightDiamond
import com.example.ui.theme.CardBackRoyalBlue
import com.example.ui.theme.CardSuitBlack
import com.example.ui.theme.CardSuitRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.JadePrimary
import com.example.ui.theme.SlateInk
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlin.math.abs
import kotlin.math.roundToInt

private fun DrawScope.drawDiamondLatticeBack() {
    drawRect(color = CardBackRoyalBlue)
    val cols = 4
    val rows = 5
    val tileW = size.width / cols
    val tileH = size.height / rows
    for (r in 0..rows) {
        for (c in 0..cols) {
            val cx = c * tileW
            val cy = r * tileH
            val path = Path().apply {
                moveTo(cx, cy - tileH * 0.45f)
                lineTo(cx + tileW * 0.45f, cy)
                lineTo(cx, cy + tileH * 0.45f)
                lineTo(cx - tileW * 0.45f, cy)
                close()
            }
            val color = if ((r + c) % 2 == 0) CardBackLightDiamond else CardBackDarkDiamond
            drawPath(path = path, color = color.copy(alpha = 0.78f))
        }
    }
    drawLine(
        color = Color.White.copy(alpha = 0.25f),
        start = Offset(0f, 0f),
        end = Offset(size.width, 0f),
        strokeWidth = 1f,
    )
}

@Composable
fun PlayingCardView(
    card: PlayingCard,
    selected: Boolean = false,
    compact: Boolean = false,
    handCompact: Boolean = false,
    mini: Boolean = false,
    micro: Boolean = false,
    draggable: Boolean = false,
    cardIndex: Int = 0,
    totalCards: Int = 1,
    slotStepPx: Float = 0f,
    onClick: (() -> Unit)? = null,
    onFlickUp: (() -> Unit)? = null,
    onDragPreview: ((Int, Float) -> Unit)? = null,
    onReorderToIndex: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = LocalReducedMotion.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val selectedLiftPx = with(density) { (if (selected) -12.dp else 0.dp).toPx() }
    val dragOffsetY = remember(card.id) { Animatable(selectedLiftPx) }
    var dragOffsetX by remember(card.id) { mutableFloatStateOf(0f) }
    var isReordering by remember(card.id) { mutableStateOf(false) }

    LaunchedEffect(selected, reducedMotion) {
        if (!isReordering) {
            dragOffsetY.animateTo(
                targetValue = selectedLiftPx,
                animationSpec = FluidMotion.defaultSpring(reducedMotion),
            )
        }
    }

    val cardWidth = when {
        micro -> 23.dp
        mini -> 32.dp
        compact -> 38.dp
        handCompact -> 42.dp
        else -> 48.dp
    }
    val cardHeight = when {
        micro -> 31.dp
        mini -> 46.dp
        compact -> 54.dp
        handCompact -> 60.dp
        else -> 70.dp
    }
    val suitColor = if (card.suit.isRed) CardSuitRed else CardSuitBlack
    val borderColor by animateColorAsState(
        targetValue = when {
            isReordering -> GoldAccent
            selected -> JadePrimary
            else -> Color(0xFFCBD5E1)
        },
        animationSpec = FluidMotion.defaultSpring(reducedMotion),
        label = "cardBorder",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isReordering || selected) 2.dp else 1.dp,
        animationSpec = FluidMotion.defaultSpring(reducedMotion),
        label = "cardBorderW",
    )
    val dragScale by animateFloatAsState(
        targetValue = if (isReordering) 1.08f else 1f,
        animationSpec = FluidMotion.defaultSpring(reducedMotion),
        label = "cardDragScale",
    )

    val gestureModifier = if (draggable && !mini && !micro) {
        Modifier.pointerInput(card.id, selected, cardIndex, totalCards, slotStepPx) {
            val touchSlop = viewConfiguration.touchSlop
            val longPressMs = viewConfiguration.longPressTimeoutMillis
            val maxDownOvershootPx = with(density) { 36.dp.toPx() }
            val flickThresholdPx = with(density) { -56.dp.toPx() }
            val effectiveStepPx = if (slotStepPx > 4f) slotStepPx else with(density) { 26.dp.toPx() }

            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                var longPressed = false
                var movedBeforeTimeout = false
                var verticalDragStarted = false

                if (selected && onReorderToIndex != null) {
                    try {
                        withTimeout(longPressMs) {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    break
                                }
                                val delta = change.position - down.position
                                if (abs(delta.x) > touchSlop || abs(delta.y) > touchSlop) {
                                    movedBeforeTimeout = true
                                    if (abs(delta.y) > abs(delta.x) && onFlickUp != null) {
                                        verticalDragStarted = true
                                    }
                                    break
                                }
                            }
                        }
                        if (!movedBeforeTimeout) {
                            val currentPressed = currentEvent.changes.any { it.id == down.id && it.pressed }
                            if (currentPressed) {
                                longPressed = true
                            }
                        }
                    } catch (_: TimeoutCancellationException) {
                        longPressed = true
                    }
                } else if (onFlickUp != null) {
                    // Wait for movement to detect quick vertical flick-up when not selected
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val delta = change.position - down.position
                        if (abs(delta.y) > touchSlop && abs(delta.y) > abs(delta.x)) {
                            verticalDragStarted = true
                            break
                        } else if (abs(delta.x) > touchSlop) {
                            break
                        }
                    }
                }

                if (longPressed && selected && onReorderToIndex != null) {
                    isReordering = true
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    var accumX = 0f
                    dragOffsetX = 0f
                    onDragPreview?.invoke(cardIndex, 0f)

                    drag(down.id) { change ->
                        val dx = change.positionChange().x
                        change.consume()
                        accumX += dx
                        dragOffsetX = accumX
                        onDragPreview?.invoke(cardIndex, accumX)
                    }

                    val deltaSlots = (accumX / effectiveStepPx).roundToInt()
                    val targetIndex = (cardIndex + deltaSlots).coerceIn(0, (totalCards - 1).coerceAtLeast(0))
                    isReordering = false
                    dragOffsetX = 0f
                    onDragPreview?.invoke(-1, 0f)
                    if (targetIndex != cardIndex) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onReorderToIndex(targetIndex)
                    }
                } else if (verticalDragStarted && onFlickUp != null) {
                    val velocityTracker = VelocityTracker()
                    scope.launch { dragOffsetY.stop() }
                    drag(down.id) { change ->
                        val dy = change.positionChange().y
                        change.consume()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        val raw = dragOffsetY.value + dy
                        val bounded = if (raw > 0f) {
                            FluidMotion.rubberband(raw, maxDownOvershootPx)
                        } else {
                            raw.coerceAtLeast(-with(density) { 76.dp.toPx() })
                        }
                        scope.launch { dragOffsetY.snapTo(bounded) }
                    }
                    val velocityY = velocityTracker.calculateVelocity().y
                    val projected = dragOffsetY.value + FluidMotion.projectMomentum(velocityY)
                    if (projected < flickThresholdPx) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onFlickUp()
                    } else if (projected < with(density) { -10.dp.toPx() } && !selected && onClick != null) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    } else if (projected > with(density) { 6.dp.toPx() } && selected && onClick != null) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                    scope.launch {
                        dragOffsetY.animateTo(
                            targetValue = selectedLiftPx,
                            initialVelocity = velocityY,
                            animationSpec = FluidMotion.momentumSpring(reducedMotion),
                        )
                    }
                }
            }
        }
    } else Modifier

    val pressModifier = if (onClick != null) {
        Modifier
            .fluidPressScale(pressedScale = 0.96f)
            .clickable {
                if (!isReordering) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            }
    } else Modifier

    Surface(
        modifier = modifier
            .let { if (isReordering) it.zIndex(30f) else it }
            .offset { IntOffset(dragOffsetX.roundToInt(), dragOffsetY.value.roundToInt()) }
            .graphicsLayer {
                scaleX = dragScale
                scaleY = dragScale
            }
            .size(width = cardWidth, height = cardHeight)
            .then(gestureModifier)
            .then(pressModifier),
        shape = RoundedCornerShape(if (micro) 5.dp else if (mini) 7.dp else 9.dp),
        color = Color.White,
        shadowElevation = if (isReordering) 14.dp else if (selected) 9.dp else if (micro || mini) 2.dp else 4.dp,
        border = BorderStroke(borderWidth, borderColor),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = if (micro) 2.dp else if (mini) 2.5.dp else 3.5.dp,
                    vertical = if (micro) 1.5.dp else if (mini) 2.5.dp else 3.dp,
                ),
        ) {
            // Top-left stacked Rank + small Suit (matches reference card design cleanly)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.align(Alignment.TopStart),
            ) {
                Text(
                    text = card.rank.label,
                    color = suitColor,
                    fontSize = when {
                        micro -> 8.5.sp
                        mini -> 10.5.sp
                        compact -> 12.sp
                        handCompact -> 13.sp
                        else -> 14.sp
                    },
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = if (card.rank.label.length > 1) (-0.6).sp else 0.sp,
                    maxLines = 1,
                    softWrap = false,
                    lineHeight = if (micro) 9.sp else if (mini) 11.sp else 13.5.sp,
                )
                Text(
                    text = card.suit.symbol,
                    color = suitColor,
                    fontSize = when {
                        micro -> 7.5.sp
                        mini -> 9.sp
                        compact -> 10.sp
                        handCompact -> 11.sp
                        else -> 12.sp
                    },
                    lineHeight = if (micro) 8.sp else 11.sp,
                )
            }

            // Large crisp Suit pip anchored at Bottom-Right (matches reference card design)
            Text(
                text = card.suit.symbol,
                color = suitColor,
                fontSize = when {
                    micro -> 11.sp
                    mini -> 17.sp
                    compact -> 20.sp
                    handCompact -> 23.sp
                    else -> 26.sp
                },
                lineHeight = when {
                    micro -> 12.sp
                    mini -> 18.sp
                    compact -> 21.sp
                    handCompact -> 24.sp
                    else -> 27.sp
                },
                modifier = Modifier.align(Alignment.BottomEnd),
            )
        }
    }
}

@Composable
fun PlayingCardBackView(
    compact: Boolean = false,
    handCompact: Boolean = false,
    accentColor: Color = CardBackRoyalBlue,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val width = when {
        compact -> 38.dp
        handCompact -> 42.dp
        else -> 52.dp
    }
    val height = when {
        compact -> 54.dp
        handCompact -> 60.dp
        else -> 76.dp
    }
    val clickMod = if (onClick != null) {
        Modifier
            .fluidPressScale(pressedScale = 0.95f)
            .clickable { onClick() }
    } else Modifier

    Surface(
        modifier = modifier
            .size(width = width, height = height)
            .then(clickMod),
        shape = RoundedCornerShape(9.dp),
        color = Color.White,
        border = BorderStroke(1.5.dp, Color.White),
        shadowElevation = 4.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(2.5.dp)
                .clip(RoundedCornerShape(6.dp))
                .border(0.6.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawDiamondLatticeBack()
            }
        }
    }
}

@Composable
fun FannedCardBacks(
    count: Int,
    accentColor: Color = CardBackRoyalBlue,
    modifier: Modifier = Modifier,
) {
    val visibleBacks = count.coerceIn(0, 5)
    if (visibleBacks == 0) {
        Surface(
            modifier = modifier.height(24.dp),
            shape = RoundedCornerShape(7.dp),
            color = Color(0xFFF1F5F9),
            border = BorderStroke(1.dp, HairlineSlate),
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("0", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF64748B))
            }
        }
        return
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((-13).dp),
        ) {
            repeat(visibleBacks) {
                Surface(
                    modifier = Modifier.size(width = 18.dp, height = 24.dp),
                    shape = RoundedCornerShape(4.dp),
                    color = accentColor,
                    border = BorderStroke(1.2.dp, Color.White),
                    shadowElevation = 2.dp,
                ) {}
            }
        }
        Surface(
            shape = RoundedCornerShape(7.dp),
            color = accentColor.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        ) {
            Text(
                text = "$count",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
            )
        }
    }
}

@Composable
fun MiniCardBack(
    count: Int? = null,
    accentColor: Color = CardBackRoyalBlue,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.size(width = 28.dp, height = 39.dp),
        shape = RoundedCornerShape(6.dp),
        color = Color.White,
        border = BorderStroke(1.2.dp, Color.White),
        shadowElevation = 3.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(2.dp)
                .clip(RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawDiamondLatticeBack()
            }
            if (count != null) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color(0xB3162D5A),
                ) {
                    Text(
                        text = count.toString(),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 3.5.dp, vertical = 0.5.dp),
                    )
                }
            }
        }
    }
}

@Suppress("UNUSED_PARAMETER")
@Composable
fun PlayerAvatarBadge(
    avatarId: String,
    frameId: String = "jade_classic",
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val customPhoto = remember(avatarId) { AvatarImageStorage.loadAvatarBitmap(context, avatarId) }
    val isCustomPhotoId = avatarId.startsWith("photo_")
    val avatar = GameCatalog.avatarById(avatarId)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (isCustomPhotoId) JadePrimary else Color(avatar.bgHex))
            .border(width = 1.5.dp, color = Color.White.copy(alpha = 0.85f), shape = CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        when {
            customPhoto != null -> Image(
                bitmap = customPhoto,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            isCustomPhotoId -> Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(size * 0.56f),
            )
            else -> Text(
                text = avatar.glyph,
                fontSize = (size.value * 0.48f).sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun BeginnerGuideDialog(
    initialGame: VietnameseGameType = VietnameseGameType.TIEN_LEN_MN,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val games = VietnameseGameType.entries
    var selectedTab by remember { mutableIntStateOf(games.indexOf(initialGame).coerceAtLeast(0)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = strings.beginnerGuide,
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    edgePadding = 0.dp,
                    containerColor = Color.Transparent,
                ) {
                    games.forEachIndexed { idx, g ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = {
                                Text(
                                    text = if (strings.isVietnamese) g.titleVi else g.titleEn,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            },
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                val activeGame = games[selectedTab]
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val bullets = guideBullets(activeGame, strings.isVietnamese)
                    bullets.forEach { (title, body) ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = body,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close)
            }
        },
    )
}

private fun guideBullets(game: VietnameseGameType, isVi: Boolean): List<Pair<String, String>> {
    return when (game) {
        VietnameseGameType.TIEN_LEN_MN -> if (isVi) listOf(
            "Luật chia & đi đầu" to "Mỗi người 13 lá. Ai cầm 3♠ đi trước và phải đánh bộ có chứa 3♠. Tới Trắng thắng ngay nếu có Tứ quý 2, Sảnh rồng, 5 đôi thông hoặc 6 đôi.",
            "Thứ tự & Chặt Heo" to "3 < 4 < ... < A < 2 (Heo); chất ♠ < ♣ < ♦ < ♥. 3 đôi thông chặt 1 Heo; Tứ quý chặt đôi Heo; 4 đôi thông chặt cả Tứ quý.",
            "Xếp bài & Đánh nhanh" to "Chạm để nâng lá bài lên rồi giữ và kéo sang vị trí muốn xếp, bấm Xếp bài để sắp nhanh, hoặc vuốt lá bài lên trên để đánh nhanh.",
        ) else listOf(
            "Deal & Opening" to "13 cards each. Holder of 3♠ leads and must include 3♠. Instant win on Four 2s, Dragon Straight, 5 Consecutive Pairs, or 6 Pairs.",
            "Ranking & Bombs" to "3 < ... < A < 2 (♠ < ♣ < ♦ < ♥). 3 pairs beat single 2; Quads beat pair of 2s; 4 pairs beat Quads.",
            "Sort & Play" to "Tap a card to raise it, then press-and-hold and drag to reorder, tap Sort, or flick cards upward to play.",
        )

        VietnameseGameType.SAM_LOC -> if (isVi) listOf(
            "Mục tiêu & Báo Sâm" to "10 lá mỗi người. Đánh hết bài trước để thắng; không được để lá 2 cuối cùng (thối 2). Ở lượt đầu có thể Báo Sâm để giành quyền đánh hết không bị chặn!",
            "Sảnh & Chất" to "Không phân biệt chất. Chấp nhận cả sảnh A-2-3 và 2-3-4 (không có K-A-2).",
            "Báo 1 & Tứ quý" to "Khi còn 1 lá sẽ Báo 1! Người chặn trước mặt nên đánh lá cao nhất. Tứ quý chặt được một lá 2.",
        ) else listOf(
            "Goal & Declare Sam" to "10 cards each. Cannot finish with a 2. On turn 0 you can Declare Sam to lead and sweep unblocked!",
            "Suits & Straights" to "Suits ignored. Supports low straights A-2-3 and 2-3-4 (no K-A-2 wrap).",
            "Last Card & Bombs" to "Warning triggers at 1 card left. Four of a Kind beats any single 2.",
        )

        VietnameseGameType.PHOM -> if (isVi) listOf(
            "Mục tiêu & Chia bài" to "Người đi đầu 10 lá, các nhà khác 9 lá. Tạo Phỏm (3-4 lá cùng số hoặc 3+ lá liên tiếp cùng chất).",
            "Ăn bài & Bốc Nọc" to "Mỗi lượt Bốc 1 lá Nọc hoặc Ăn lá đối thủ vừa đánh nếu ghép được Phỏm, sau đó đánh 1 lá rác.",
            "Hạ Phỏm & Gửi Bài" to "Đến vòng 4 (hoặc khi Ù), bấm Hạ Phỏm xuống bàn. Chọn lá rác phù hợp rồi chạm trực tiếp vào bộ Phỏm đã hạ để Gửi/Úp bài lên trên nhằm giảm điểm!",
        ) else listOf(
            "Goal" to "First player gets 10 cards, others 9. Form melds (3+ same rank or 3+ suited sequence).",
            "Turn Flow" to "Draw from Deck or Claim discard if it forms a meld, then discard 1 card.",
            "Lay & Attach (Gửi)" to "In Round 4, lay down melds, then select deadwood cards and tap any highlighted meld on the table to attach them!",
        )

        VietnameseGameType.BA_CAY -> if (isVi) listOf(
            "Bộ bài 36 lá & Chương" to "Dùng bài A..9 (A=1, 2..9 giữ nguyên), chia 3 lá mỗi người. Có 1 người làm Chương.",
            "Tính điểm & Sáp" to "Tổng 3 lá lấy hàng đơn vị (tròn 10/20 là 10 điểm). Sáp (3 lá giống số) lớn hơn cả 10 điểm!",
            "Nặn bài" to "Chạm từng lá úp để lật nặn từng lá hoặc bấm Lật Bài để so điểm toàn bàn.",
        ) else listOf(
            "36-Card Deck" to "Cards A..9 (3 cards each) with one Dealer seat.",
            "Scoring & Trips" to "Sum mod 10 (10 is highest normal hand). Three of a Kind (Sáp) beats all point totals!",
            "Interactive Peek" to "Tap individual face-down cards to peek, or tap Reveal to compare all seats.",
        )
    }
}
