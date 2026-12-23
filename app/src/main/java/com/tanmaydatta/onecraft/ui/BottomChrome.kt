/*
 * OneCraft — OpenTune BottomChrome Dock & NavRail
 * Copyright (C) 2025-2026 Tanmay Datta
 * Contracts, dimensions, and motion modes adapted from OpenTune (justshivv/Opentune, GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.ui.bridge.DockLens
import com.tanmaydatta.onecraft.ui.bridge.DockMotion
import com.tanmaydatta.onecraft.ui.components.glass
import com.tanmaydatta.onecraft.ui.components.lensSource
import com.tanmaydatta.onecraft.ui.components.raisedLens
import com.tanmaydatta.onecraft.ui.components.rememberLensSource
import com.tanmaydatta.onecraft.ui.theme.AppIcons
import com.tanmaydatta.onecraft.ui.theme.LocalReduceAnimation

val CHROME_TAB_HEIGHT: Dp = 62.dp
val CHROME_MINI_HEIGHT: Dp = 56.dp
val MINI_ROW: Dp = 64.dp
val DOCK_INSET: Dp = 5.dp

fun dockWidth(availableWidth: Dp): Dp {
    val minDock = DOCK_INSET * 2
    val target = availableWidth - CHROME_TAB_HEIGHT - 10.dp
    return if (target > minDock) target else minDock
}

@Immutable
data class ChromeTab(
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon,
    val testTag: String = "dock_tab_${label.lowercase()}",
)

@Composable
fun BottomChrome(
    inline: Boolean,
    tabs: List<ChromeTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onExpand: () -> Unit,
    searchSelected: Boolean,
    onSearch: () -> Unit,
    mini: (@Composable (inline: Boolean, modifier: Modifier) -> Unit)?,
    modifier: Modifier = Modifier,
    motion: DockMotion = DockMotion.MINIMIZE,
    lens: DockLens = DockLens.STRETCH,
    applyNavBarPadding: Boolean = true,
) {
    val reduce = LocalReduceAnimation.current
    val cs = MaterialTheme.colorScheme
    val dark = cs.surface.luminance() <= 0.5f

    val foldProgress by animateFloatAsState(
        targetValue = if (inline) 1f else 0f,
        animationSpec = if (reduce) spring(stiffness = Spring.StiffnessHigh) else spring(
            dampingRatio = when (motion) {
                DockMotion.MINIMIZE -> 0.80f
                DockMotion.CAPSULE -> 0.72f
                DockMotion.SINK -> 0.86f
            },
            stiffness = 380f,
        ),
        label = "dock_fold_progress",
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .then(if (applyNavBarPadding) Modifier.navigationBarsPadding() else Modifier)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val maxW = maxWidth
        val openDockW = dockWidth(maxW)
        val safeSelected = selected.coerceIn(0, (tabs.size - 1).coerceAtLeast(0))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (mini != null && !inline) {
                mini(
                    false,
                    Modifier
                        .fillMaxWidth()
                        .height(MINI_ROW),
                )
            }

            if (maxW > DOCK_INSET * 2 + 12.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (inline && mini != null) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(CHROME_TAB_HEIGHT)
                                .clickable(onClick = onExpand),
                        ) {
                            mini(true, Modifier.fillMaxSize())
                        }
                    } else {
                        val lensSrc = rememberLensSource()
                        Box(
                            modifier = Modifier
                                .width(openDockW)
                                .height(CHROME_TAB_HEIGHT)
                                .graphicsLayer {
                                    when (motion) {
                                        DockMotion.SINK -> translationY = foldProgress * 18.dp.toPx()
                                        DockMotion.CAPSULE -> scaleX = 1f - 0.10f * foldProgress
                                        DockMotion.MINIMIZE -> Unit
                                    }
                                    alpha = (1f - foldProgress * 0.9f).coerceIn(0f, 1f)
                                }
                                .glass(
                                    shape = CircleShape,
                                    tint = if (dark) Color(0xFF12151C).copy(alpha = 0.34f) else Color.White.copy(alpha = 0.24f),
                                    touchResponse = true,
                                    swell = false,
                                )
                                .lensSource(lensSrc)
                                .padding(DOCK_INSET),
                        ) {
                            if (tabs.isNotEmpty()) {
                                BoxWithConstraints(Modifier.fillMaxSize()) {
                                    val tabW = maxWidth / tabs.size
                                    val pillX by animateDpAsState(
                                        targetValue = tabW * safeSelected,
                                        animationSpec = if (reduce) {
                                            tween(0)
                                        } else {
                                            when (lens) {
                                                DockLens.STRETCH -> spring(dampingRatio = 0.68f, stiffness = 420f)
                                                DockLens.JELLY -> spring(dampingRatio = 0.56f, stiffness = 360f)
                                                DockLens.GLIDE -> spring(dampingRatio = 0.90f, stiffness = 520f)
                                            }
                                        },
                                        label = "dock_lens_x",
                                    )

                                    Box(
                                        modifier = Modifier
                                            .offset(x = pillX)
                                            .width(tabW)
                                            .fillMaxHeight()
                                            .raisedLens(lensSrc, CircleShape, dark)
                                            .background(
                                                color = cs.primaryContainer.copy(alpha = if (dark) 0.42f else 0.56f),
                                                shape = CircleShape,
                                            )
                                    )

                                    Row(Modifier.fillMaxSize()) {
                                        tabs.forEachIndexed { idx, tab ->
                                            val isSelected = idx == safeSelected && !searchSelected
                                            val tint by animateColorAsState(
                                                targetValue = if (isSelected) cs.primary else cs.onSurfaceVariant,
                                                animationSpec = tween(if (reduce) 0 else 180),
                                                label = "dock_tab_tint_$idx",
                                            )
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .clip(CircleShape)
                                                    .clickable(
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        indication = null,
                                                        role = Role.Tab,
                                                        onClick = { onSelect(idx) },
                                                    )
                                                    .testTag(tab.testTag),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                            ) {
                                                Icon(
                                                    imageVector = if (isSelected) tab.selectedIcon else tab.icon,
                                                    contentDescription = tab.label,
                                                    tint = tint,
                                                    modifier = Modifier.size(22.dp),
                                                )
                                                Spacer(Modifier.height(2.dp))
                                                Text(
                                                    text = tab.label,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 10.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    ),
                                                    color = tint,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.width(10.dp))

                    SearchOrb(
                        selected = searchSelected,
                        onClick = onSearch,
                    )
                }
            }
        }
    }
}

@Composable
fun SearchOrb(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val dark = cs.surface.luminance() <= 0.5f
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.Transparent,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(CHROME_TAB_HEIGHT)
            .glass(
                shape = CircleShape,
                tint = when {
                    selected -> cs.primaryContainer.copy(alpha = 0.68f)
                    dark -> Color(0xFF12151C).copy(alpha = 0.34f)
                    else -> Color.White.copy(alpha = 0.24f)
                },
            )
            .semantics { contentDescription = "Search" }
            .testTag("nav_tab_search"),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = AppIcons.Search,
                contentDescription = "Search",
                tint = if (selected) cs.primary else cs.onSurface,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
fun NavRail(
    tabs: List<ChromeTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    searchSelected: Boolean,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val dark = cs.surface.luminance() <= 0.5f

    Column(
        modifier = modifier
            .width(RAIL_GUTTER)
            .padding(horizontal = 12.dp, vertical = 16.dp)
            .glass(
                shape = RoundedCornerShape(32.dp),
                tint = if (dark) cs.surfaceContainerHigh.copy(alpha = 0.84f) else cs.surfaceContainerLowest.copy(alpha = 0.88f),
                swell = false,
            )
            .border(
                width = 0.8.dp,
                brush = Brush.verticalGradient(
                    0f to Color.White.copy(alpha = if (dark) 0.16f else 0.6f),
                    1f to Color.White.copy(alpha = if (dark) 0.06f else 0.25f),
                ),
                shape = RoundedCornerShape(32.dp),
            )
            .padding(vertical = 12.dp, horizontal = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        tabs.forEachIndexed { idx, tab ->
            val isSelected = idx == selected && !searchSelected
            val bg by animateColorAsState(
                targetValue = if (isSelected) cs.primaryContainer else Color.Transparent,
                label = "rail_bg_$idx",
            )
            val tint = if (isSelected) cs.onPrimaryContainer else cs.onSurfaceVariant
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(bg)
                    .clickable(role = Role.Tab) { onSelect(idx) }
                    .padding(vertical = 10.dp)
                    .testTag(tab.testTag),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(
                    imageVector = if (isSelected) tab.selectedIcon else tab.icon,
                    contentDescription = tab.label,
                    tint = tint,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(48.dp)
                .clip(CircleShape)
                .background(if (searchSelected) cs.primaryContainer else cs.surfaceContainerHighest.copy(alpha = 0.6f))
                .clickable(onClick = onSearch)
                .testTag("nav_rail_search"),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AppIcons.Search,
                contentDescription = "Search",
                tint = if (searchSelected) cs.onPrimaryContainer else cs.onSurface,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
