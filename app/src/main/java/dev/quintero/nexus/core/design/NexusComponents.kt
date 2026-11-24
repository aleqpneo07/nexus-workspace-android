package dev.quintero.nexus.core.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Chamfered armor-plate shape (top-right and bottom-left diagonal cuts) using native CutCornerShape.
 */
@Composable
fun rememberArmorShape(chamfer: Dp = 12.dp): Shape =
    remember(chamfer) {
        CutCornerShape(
            topStart = 4.dp,
            topEnd = chamfer,
            bottomEnd = 4.dp,
            bottomStart = chamfer
        )
    }

/**
 * Lightweight Stark x Doom HUD grid + soft radial glows backdrop.
 */
@Composable
fun NexusHudBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = NightBgDeep)
        if (size.width <= 1f || size.height <= 1f) return@Canvas

        // Subtle Latveria emerald top-left glow & Stark crimson bottom-right glow
        val emeraldRadius = (size.maxDimension * 0.45f).coerceAtLeast(1f)
        val crimsonRadius = (size.maxDimension * 0.42f).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(DoomEmerald.copy(alpha = 0.08f), Color.Transparent),
                center = Offset(size.width * 0.14f, size.height * 0.10f),
                radius = emeraldRadius
            ),
            radius = emeraldRadius,
            center = Offset(size.width * 0.14f, size.height * 0.10f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(StarkCrimson.copy(alpha = 0.07f), Color.Transparent),
                center = Offset(size.width * 0.88f, size.height * 0.88f),
                radius = crimsonRadius
            ),
            radius = crimsonRadius,
            center = Offset(size.width * 0.88f, size.height * 0.88f)
        )

        // Lightweight tactical HUD coordinate grid
        val step = 34.dp.toPx()
        val lineColor = Color.White.copy(alpha = 0.022f)
        var x = step
        while (x < size.width) {
            drawLine(color = lineColor, start = Offset(x, 0f), end = Offset(x, size.height), strokeWidth = 0.7f)
            x += step
        }
        var y = step
        while (y < size.height) {
            drawLine(color = lineColor, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = 0.7f)
            y += step
        }
    }
}

/**
 * Unified Stark x Doom tactical top header shared across all 9 Nexus modules.
 */
@Composable
fun NexusModuleTopBar(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    iconContainerColor: Color,
    onBackToHub: () -> Unit,
    modifier: Modifier = Modifier,
    backTestTag: String? = null,
    backContentDescription: String = "Volver a Nexus Prime",
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: (@Composable () -> Unit)? = null
) {
    val backModifier = Modifier
        .size(38.dp)
        .let { if (!backTestTag.isNullOrBlank()) it.testTag(backTestTag) else it }

    Surface(
        color = NightBgSurface,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onBackToHub,
                    shape = RoundedCornerShape(11.dp),
                    color = NightCardSurface,
                    border = BorderStroke(1.dp, NightGlassHighlight),
                    modifier = backModifier
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = backContentDescription,
                            tint = TextStarlight,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(iconContainerColor)
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                listOf(accentColor.copy(alpha = 0.65f), StarkGold.copy(alpha = 0.35f))
                            ),
                            shape = RoundedCornerShape(11.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextMoonlight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMutedSlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions
                )
            }

            bottomBar?.invoke()

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                DoomEmerald.copy(alpha = 0.55f),
                                accentColor.copy(alpha = 0.8f),
                                StarkGold.copy(alpha = 0.55f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }
    }
}

/**
 * Tactical HUD section divider with metallic gradient hairline.
 */
@Composable
fun NexusSectionHeader(
    title: String,
    trailingText: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "// ${title.uppercase()}",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp
            ),
            color = StarkGold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(StarkGold.copy(alpha = 0.4f), DoomEmerald.copy(alpha = 0.18f), Color.Transparent)
                    )
                )
        )
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = TextMutedSlate,
                maxLines = 1
            )
        }
    }
}

/**
 * Armored elevated card with chamfered cut and subtle Stark/Doom border.
 */
@Composable
fun NexusAccentCard(
    accentColor: Color,
    modifier: Modifier = Modifier,
    shape: Shape = rememberArmorShape(12.dp),
    containerColor: Color = NightCardSurface,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val border = BorderStroke(
        width = 1.dp,
        brush = Brush.linearGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.40f),
                NightGlassHighlight,
                DoomEmerald.copy(alpha = 0.18f)
            )
        )
    )
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = containerColor,
            border = border,
            modifier = modifier
        ) {
            Column(content = content)
        }
    } else {
        Surface(
            shape = shape,
            color = containerColor,
            border = border,
            modifier = modifier
        ) {
            Column(content = content)
        }
    }
}

/**
 * Compact KPI tile used in module top strips with chamfered edge, aligned mono value and icon badge.
 */
@Composable
fun NexusKpiTile(
    label: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null
) {
    val armorShape = rememberArmorShape(9.dp)
    val border = BorderStroke(
        width = 1.dp,
        brush = Brush.linearGradient(
            listOf(accentColor.copy(alpha = 0.36f), MinimalHairline)
        )
    )
    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = TextMutedSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor.copy(alpha = 0.88f),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextStarlight.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = armorShape,
            color = NightSubtleElevated,
            border = border,
            modifier = modifier
        ) {
            content()
        }
    } else {
        Surface(
            shape = armorShape,
            color = NightSubtleElevated,
            border = border,
            modifier = modifier
        ) {
            content()
        }
    }
}
