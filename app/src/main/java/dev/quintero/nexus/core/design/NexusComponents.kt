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
 * Subtle Stark armor chamfer shape for hero HUD surfaces.
 */
@Composable
fun rememberArmorShape(chamfer: Dp = 10.dp): Shape =
    remember(chamfer) {
        CutCornerShape(
            topStart = 4.dp,
            topEnd = chamfer,
            bottomEnd = 4.dp,
            bottomStart = chamfer
        )
    }

/**
 * Minimalist Stark Obsidian icon badge: matte titanium frame with hairline metallic border
 * and a crisp single-stroke icon tinted cleanly without loud saturated fills.
 */
@Composable
fun NexusMinimalIconBadge(
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    containerSize: Dp = 38.dp,
    iconSize: Dp = 19.dp,
    cornerRadius: Dp = 11.dp,
    contentDescription: String? = null
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(containerSize)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.10f),
                        ObsidianGlass
                    )
                )
            )
            .border(
                width = 0.85.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.34f),
                        NightGlassHighlight.copy(alpha = 0.55f),
                        MinimalHairline
                    )
                ),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = accentColor.copy(alpha = 0.94f),
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Minimalist Stark Obsidian HUD backdrop: deep OLED base, ultra-subtle Arc atmospheric glow,
 * and clean precision dot-matrix coordinates (zero visual clutter).
 */
@Composable
fun NexusHudBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = NightBgDeep)
        if (size.width <= 1f || size.height <= 1f) return@Canvas

        // Very subtle top Arc atmosphere + titanium vignette
        val topGlowRadius = (size.maxDimension * 0.48f).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ArcReactorCyan.copy(alpha = 0.048f), Color.Transparent),
                center = Offset(size.width * 0.82f, size.height * 0.05f),
                radius = topGlowRadius
            ),
            radius = topGlowRadius,
            center = Offset(size.width * 0.82f, size.height * 0.05f)
        )

        val bottomGlowRadius = (size.maxDimension * 0.40f).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(StarkGold.copy(alpha = 0.025f), Color.Transparent),
                center = Offset(size.width * 0.12f, size.height * 0.92f),
                radius = bottomGlowRadius
            ),
            radius = bottomGlowRadius,
            center = Offset(size.width * 0.12f, size.height * 0.92f)
        )

        // Minimalist HUD precision dot-matrix
        val step = 28.dp.toPx()
        val dotRadius = 0.8.dp.toPx()
        val dotColor = Color.White.copy(alpha = 0.045f)
        var y = step
        while (y < size.height) {
            var x = step
            while (x < size.width) {
                drawCircle(color = dotColor, radius = dotRadius, center = Offset(x, y))
                x += step
            }
            y += step
        }
    }
}

/**
 * Unified minimalist Stark Obsidian top header shared across all 11 Nexus modules.
 * Clean single-accent hairline below the bar (no multi-color gradient noise).
 */
@Composable
fun NexusModuleTopBar(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    @Suppress("UNUSED_PARAMETER") iconContainerColor: Color,
    onBackToHub: () -> Unit,
    modifier: Modifier = Modifier,
    backTestTag: String? = null,
    backContentDescription: String = "Volver a Nexus Prime",
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: (@Composable () -> Unit)? = null
) {
    val backModifier = Modifier
        .size(36.dp)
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
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onBackToHub,
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianGlass,
                    border = BorderStroke(0.85.dp, MinimalHairline),
                    modifier = backModifier
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = backContentDescription,
                            tint = TextStarlight,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                NexusMinimalIconBadge(
                    icon = icon,
                    accentColor = accentColor,
                    containerSize = 34.dp,
                    iconSize = 17.dp,
                    cornerRadius = 10.dp
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.15).sp
                        ),
                        color = TextMoonlight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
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

            // Crisp single-accent titanium hairline
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MinimalHairline.copy(alpha = 0.45f),
                                MinimalHairline,
                                accentColor.copy(alpha = 0.55f),
                                MinimalHairline,
                                MinimalHairline.copy(alpha = 0.45f)
                            )
                        )
                    )
            )
        }
    }
}

/**
 * Clean minimalist editorial section divider with micro titanium-accent bar.
 */
@Composable
fun NexusSectionHeader(
    title: String,
    trailingText: String? = null,
    modifier: Modifier = Modifier,
    accentColor: Color = TitaniumSilver.copy(alpha = 0.65f)
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(11.dp)
                    .clip(RoundedCornerShape(50))
                    .background(accentColor)
            )
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.4.sp
                ),
                color = TextStarlight.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
                .height(0.85.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(MinimalHairline, Color.Transparent)
                    )
                )
        )
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp
                ),
                color = TextMutedSlate.copy(alpha = 0.85f),
                maxLines = 1
            )
        }
    }
}

/**
 * Minimalist elevated Obsidian card with crisp single-accent metallic hairline border.
 */
@Composable
fun NexusAccentCard(
    accentColor: Color,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    containerColor: Color = NightCardSurface,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val border = BorderStroke(
        width = 0.85.dp,
        brush = Brush.linearGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.30f),
                NightGlassHighlight.copy(alpha = 0.70f),
                MinimalHairline.copy(alpha = 0.55f)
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
 * Minimalist KPI tile with clean monochrome legibility and restrained single-dot accent.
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
    val tileShape = RoundedCornerShape(14.dp)
    val border = BorderStroke(
        width = 0.85.dp,
        brush = Brush.linearGradient(
            listOf(accentColor.copy(alpha = 0.26f), MinimalHairline)
        )
    )
    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.88f))
                    )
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
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor.copy(alpha = 0.78f),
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
                color = TextMoonlight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextMutedSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = tileShape,
            color = NightSubtleElevated,
            border = border,
            modifier = modifier
        ) {
            content()
        }
    } else {
        Surface(
            shape = tileShape,
            color = NightSubtleElevated,
            border = border,
            modifier = modifier
        ) {
            content()
        }
    }
}
