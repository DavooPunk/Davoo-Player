package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.UiFastScrollStyle
import com.example.ui.theme.LocalUiCustomization
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import java.text.Normalizer
import kotlin.math.roundToInt

fun alphabeticalFastScrollLabel(value: String?): String? {
    val first = value?.trim()?.firstOrNull() ?: return null
    val baseCharacter = Normalizer.normalize(first.toString(), Normalizer.Form.NFD)
        .firstOrNull { Character.getType(it) != Character.NON_SPACING_MARK.toInt() }
        ?.uppercaseChar()
        ?: return "#"
    return baseCharacter.takeIf { it in 'A'..'Z' }?.toString() ?: "#"
}

@Composable
fun LazyColumnFastScroller(
    listState: LazyListState,
    itemCount: Int,
    modifier: Modifier = Modifier,
    headerItemCount: Int = 0,
    topPadding: Dp = 8.dp,
    bottomPadding: Dp = 12.dp,
    bubbleLabelForTrackIndex: ((Int) -> String?)? = null,
    lazyIndexForTrackIndex: ((Int) -> Int)? = null,
    styleOverride: UiFastScrollStyle? = null
) {
    val style = styleOverride ?: LocalUiCustomization.current.fastScrollStyle
    if (style == UiFastScrollStyle.HIDDEN) return

    val isScrollable by remember(listState, itemCount) {
        derivedStateOf { itemCount > 0 && (listState.canScrollForward || listState.canScrollBackward) }
    }
    val scrollFraction = remember(listState, headerItemCount) {
        derivedStateOf {
            val info = listState.layoutInfo
            val visibleCount = info.visibleItemsInfo.size
            val maxIndex = (info.totalItemsCount - visibleCount - headerItemCount).coerceAtLeast(1)
            ((listState.firstVisibleItemIndex - headerItemCount).coerceAtLeast(0).toFloat() / maxIndex)
                .coerceIn(0f, 1f)
        }
    }
    FastScroller(
        itemCount = itemCount,
        isScrollable = isScrollable,
        scrollFraction = scrollFraction,
        style = style,
        modifier = modifier,
        topPadding = topPadding,
        bottomPadding = bottomPadding,
        bubbleLabelForTrackIndex = bubbleLabelForTrackIndex,
        scrollToIndex = { trackIndex ->
            val lazyIndex = lazyIndexForTrackIndex?.invoke(trackIndex) ?: headerItemCount + trackIndex
            listState.scrollToItem(lazyIndex.coerceAtLeast(0))
        }
    )
}

@Composable
fun LazyGridFastScroller(
    gridState: LazyGridState,
    itemCount: Int,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 12.dp,
    bubbleLabelForTrackIndex: ((Int) -> String?)? = null,
    styleOverride: UiFastScrollStyle? = null
) {
    val style = styleOverride ?: LocalUiCustomization.current.fastScrollStyle
    if (style == UiFastScrollStyle.HIDDEN) return

    val isScrollable by remember(gridState, itemCount) {
        derivedStateOf { itemCount > 0 && (gridState.canScrollForward || gridState.canScrollBackward) }
    }
    val scrollFraction = remember(gridState) {
        derivedStateOf {
            val info = gridState.layoutInfo
            val maxIndex = (info.totalItemsCount - info.visibleItemsInfo.size).coerceAtLeast(1)
            (gridState.firstVisibleItemIndex.toFloat() / maxIndex).coerceIn(0f, 1f)
        }
    }
    FastScroller(
        itemCount = itemCount,
        isScrollable = isScrollable,
        scrollFraction = scrollFraction,
        style = style,
        modifier = modifier,
        topPadding = 8.dp,
        bottomPadding = bottomPadding,
        bubbleLabelForTrackIndex = bubbleLabelForTrackIndex,
        scrollToIndex = { index -> gridState.scrollToItem(index) }
    )
}

@Composable
private fun FastScroller(
    itemCount: Int,
    isScrollable: Boolean,
    scrollFraction: State<Float>,
    style: UiFastScrollStyle,
    modifier: Modifier,
    topPadding: Dp,
    bottomPadding: Dp,
    bubbleLabelForTrackIndex: ((Int) -> String?)?,
    scrollToIndex: suspend (Int) -> Unit
) {
    if (!isScrollable || style == UiFastScrollStyle.HIDDEN) return

    val density = LocalDensity.current
    val thumbHeightDp = when (style) {
        UiFastScrollStyle.MODERN_PILL -> 46.dp
        UiFastScrollStyle.MINIMAL_LINE -> 42.dp
        UiFastScrollStyle.CLASSIC_BUBBLE -> 52.dp
        UiFastScrollStyle.HIDDEN -> 0.dp
    }
    val thumbHeightPx = remember(density, thumbHeightDp) { with(density) { thumbHeightDp.toPx() } }
    var trackHeightPx by remember { mutableFloatStateOf(1f) }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var activeItemIndex by remember { mutableIntStateOf(0) }
    val scrollTargetFlow = remember { MutableStateFlow(-1) }
    val currentScrollToIndex by rememberUpdatedState(scrollToIndex)
    LaunchedEffect(scrollTargetFlow) {
        scrollTargetFlow.collectLatest { index ->
            if (index >= 0) currentScrollToIndex(index)
        }
    }
    val currentItemCount by rememberUpdatedState(itemCount)
    val currentBubbleProvider by rememberUpdatedState(bubbleLabelForTrackIndex)
    val primaryColor = MaterialTheme.colorScheme.primary
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
    val idleThumbColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val railColor = MaterialTheme.colorScheme.outline.copy(
        alpha = if (style == UiFastScrollStyle.MINIMAL_LINE) 0.16f else 0.28f
    )
    val pillShape = remember { RoundedCornerShape(100.dp) }
    val classicBubbleShape = remember {
        RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 28.dp, bottomEnd = 6.dp)
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .padding(top = topPadding, bottom = bottomPadding)
            .onSizeChanged { size -> if (size.height > 0) trackHeightPx = size.height.toFloat() }
            .testTag("fast_scroll_bar")
    ) {
        if (isDragging) {
            val rawLabel = currentBubbleProvider?.invoke(activeItemIndex)
            val displayLabel = rawLabel?.takeIf { it.isNotBlank() } ?: "${activeItemIndex + 1} / $itemCount"
            val isClassic = style == UiFastScrollStyle.CLASSIC_BUBBLE
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = if (isClassic) 38.dp else 32.dp)
                    .graphicsLayer {
                        val travel = (trackHeightPx - thumbHeightPx).coerceAtLeast(1f)
                        translationY = (dragFraction * travel).coerceIn(0f, travel)
                    }
                    .then(
                        if (isClassic && displayLabel.length <= 2) {
                            Modifier.size(48.dp)
                        } else {
                            Modifier
                        }
                    )
                    .clip(if (isClassic) classicBubbleShape else pillShape)
                    .background(primaryColor)
                    .padding(
                        horizontal = if (style == UiFastScrollStyle.MINIMAL_LINE) 10.dp else 12.dp,
                        vertical = if (style == UiFastScrollStyle.MINIMAL_LINE) 4.dp else 6.dp
                    )
                    .testTag("fast_scroll_bubble"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = displayLabel,
                    style = if (isClassic && displayLabel.length <= 2) {
                        MaterialTheme.typography.titleMedium
                    } else {
                        MaterialTheme.typography.labelLarge
                    },
                    color = onPrimaryColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .width(34.dp)
                .fillMaxHeight()
                .pointerInput(Unit) {
                    fun updateFromY(y: Float) {
                        val travel = (trackHeightPx - thumbHeightPx).coerceAtLeast(1f)
                        val fraction = ((y - thumbHeightPx / 2f) / travel).coerceIn(0f, 1f)
                        dragFraction = fraction
                        val maxIndex = (currentItemCount - 1).coerceAtLeast(0)
                        val target = (fraction * maxIndex).roundToInt().coerceIn(0, maxIndex)
                        activeItemIndex = target
                        if (scrollTargetFlow.value != target) scrollTargetFlow.value = target
                    }

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        isDragging = true
                        updateFromY(down.position.y)
                        var pointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId }
                                ?: event.changes.firstOrNull()
                            if (change == null || !change.pressed) break
                            if (change.positionChange().y != 0f) {
                                change.consume()
                                updateFromY(change.position.y)
                            }
                            pointerId = change.id
                        }
                        isDragging = false
                        scrollTargetFlow.value = -1
                    }
                },
            contentAlignment = Alignment.TopEnd
        ) {
            if (style != UiFastScrollStyle.MINIMAL_LINE || isDragging) {
                Box(
                    modifier = Modifier
                        .padding(end = if (style == UiFastScrollStyle.MINIMAL_LINE) 5.dp else 6.dp)
                        .width(if (style == UiFastScrollStyle.MINIMAL_LINE) 2.dp else 3.dp)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(railColor)
                )
            }

            when (style) {
                UiFastScrollStyle.MINIMAL_LINE -> {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = if (isDragging) 3.dp else 4.dp)
                            .graphicsLayer {
                                val travel = (trackHeightPx - thumbHeightPx).coerceAtLeast(1f)
                                translationY = ((if (isDragging) dragFraction else scrollFraction.value) * travel)
                                    .coerceIn(0f, travel)
                                alpha = if (isDragging) 1f else 0.62f
                            }
                            .width(if (isDragging) 6.dp else 3.5.dp)
                            .height(thumbHeightDp)
                            .clip(CircleShape)
                            .background(if (isDragging) primaryColor else primaryColor.copy(alpha = 0.72f))
                            .testTag("fast_scroll_thumb")
                    )
                }

                UiFastScrollStyle.MODERN_PILL -> {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 2.dp)
                            .graphicsLayer {
                                val travel = (trackHeightPx - thumbHeightPx).coerceAtLeast(1f)
                                translationY = ((if (isDragging) dragFraction else scrollFraction.value) * travel)
                                    .coerceIn(0f, travel)
                                alpha = if (isDragging) 1f else 0.80f
                            }
                            .width(if (isDragging) 12.dp else 9.dp)
                            .height(thumbHeightDp)
                            .clip(pillShape)
                            .background(if (isDragging) primaryColor else idleThumbColor)
                            .testTag("fast_scroll_thumb"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .height(16.dp)
                                .clip(CircleShape)
                                .background(if (isDragging) onPrimaryColor.copy(alpha = 0.9f) else primaryColor)
                        )
                    }
                }

                UiFastScrollStyle.CLASSIC_BUBBLE -> {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 1.dp)
                            .graphicsLayer {
                                val travel = (trackHeightPx - thumbHeightPx).coerceAtLeast(1f)
                                translationY = ((if (isDragging) dragFraction else scrollFraction.value) * travel)
                                    .coerceIn(0f, travel)
                                alpha = if (isDragging) 1f else 0.82f
                            }
                            .width(if (isDragging) 16.dp else 13.dp)
                            .height(thumbHeightDp)
                            .clip(pillShape)
                            .background(if (isDragging) primaryColor else idleThumbColor)
                            .testTag("fast_scroll_thumb"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            repeat(3) {
                                Box(
                                    modifier = Modifier
                                        .padding(vertical = 1.5.dp)
                                        .width(6.dp)
                                        .height(2.dp)
                                        .clip(CircleShape)
                                        .background(if (isDragging) onPrimaryColor else primaryColor)
                                )
                            }
                        }
                    }
                }

                UiFastScrollStyle.HIDDEN -> Unit
            }
        }
    }
}
