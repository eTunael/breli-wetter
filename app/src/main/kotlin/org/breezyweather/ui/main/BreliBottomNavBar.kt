/*
 * This file is part of Breli Wetter (fork of Breezy Weather).
 */

package org.breezyweather.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.breezyweather.R
import org.breezyweather.ui.theme.glass.GlassBackdropRegistry
import org.breezyweather.ui.theme.glass.GlassStyleConfig
import org.breezyweather.ui.theme.glass.liquidGlass

enum class BreliNavTab {
    HOME,
    LOCATIONS,
    SETTINGS,
}

@Composable
fun BreliBottomNavBar(
    registry: GlassBackdropRegistry,
    config: GlassStyleConfig,
    isDark: Boolean,
    selectedTab: BreliNavTab,
    onSelectTab: (BreliNavTab) -> Unit,
    widthPercent: Int = 86,
    heightDp: Int = 62,
    modifier: Modifier = Modifier,
) {
    val capsuleShape = RoundedCornerShape(percent = 50)
    val iconColor = if (isDark) Color.White else Color(0xFF1A1C1E)
    val barHeight = heightDp.coerceIn(48, 88).dp
    val barWidthFraction = (widthPercent.coerceIn(60, 100) / 100f)
    val iconSize = (heightDp * 0.42f).coerceIn(20f, 32f).dp
    val innerHorizontalPadding = (heightDp * 0.12f).coerceIn(4f, 10f).dp
    val innerVerticalPadding = (heightDp * 0.09f).coerceIn(4f, 9f).dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth(barWidthFraction)
                .height(barHeight)
                .liquidGlass(
                    registry = registry,
                    config = config,
                    isDark = isDark,
                    surfaceName = "bottom_nav"
                )
                .clip(capsuleShape)
                .padding(horizontal = innerHorizontalPadding, vertical = innerVerticalPadding),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavCapsuleItem(
                icon = Icons.Rounded.Home,
                contentDescription = stringResource(R.string.app_name),
                selected = selectedTab == BreliNavTab.HOME,
                iconColor = iconColor,
                iconSize = iconSize,
                isDark = isDark,
                onClick = { onSelectTab(BreliNavTab.HOME) },
                modifier = Modifier.weight(1f)
            )
            NavCapsuleItem(
                icon = Icons.Rounded.Map,
                contentDescription = stringResource(R.string.locations),
                selected = selectedTab == BreliNavTab.LOCATIONS,
                iconColor = iconColor,
                iconSize = iconSize,
                isDark = isDark,
                onClick = { onSelectTab(BreliNavTab.LOCATIONS) },
                modifier = Modifier.weight(1f)
            )
            NavCapsuleItem(
                icon = Icons.Rounded.Settings,
                contentDescription = stringResource(R.string.action_settings),
                selected = selectedTab == BreliNavTab.SETTINGS,
                iconColor = iconColor,
                iconSize = iconSize,
                isDark = isDark,
                onClick = { onSelectTab(BreliNavTab.SETTINGS) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun NavCapsuleItem(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    iconColor: Color,
    iconSize: androidx.compose.ui.unit.Dp,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val activeBg = if (isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.10f)
    val activeBorder = if (isDark) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.55f)

    Box(
        modifier = modifier
            .fillMaxHeight()
            .padding(horizontal = 4.dp)
            .clip(CircleShape)
            .then(
                if (selected) {
                    Modifier
                        .background(activeBg, CircleShape)
                        .border(1.dp, activeBorder, CircleShape)
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) iconColor else iconColor.copy(alpha = 0.72f),
            modifier = Modifier.size(iconSize)
        )
    }
}
