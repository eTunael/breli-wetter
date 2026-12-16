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
    modifier: Modifier = Modifier,
) {
    val capsuleShape = RoundedCornerShape(percent = 50)
    val iconColor = if (isDark) Color.White else Color(0xFF1A1C1E)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .fillMaxWidth()
                .height(62.dp)
                .liquidGlass(
                    registry = registry,
                    config = config,
                    isDark = isDark,
                    surfaceName = "bottom_nav",
                )
                .clip(capsuleShape)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NavCapsuleItem(
                icon = Icons.Rounded.Home,
                contentDescription = stringResource(R.string.app_name),
                selected = selectedTab == BreliNavTab.HOME,
                iconColor = iconColor,
                isDark = isDark,
                onClick = { onSelectTab(BreliNavTab.HOME) },
                modifier = Modifier.weight(1f),
            )
            NavCapsuleItem(
                icon = Icons.Rounded.Map,
                contentDescription = stringResource(R.string.locations),
                selected = selectedTab == BreliNavTab.LOCATIONS,
                iconColor = iconColor,
                isDark = isDark,
                onClick = { onSelectTab(BreliNavTab.LOCATIONS) },
                modifier = Modifier.weight(1f),
            )
            NavCapsuleItem(
                icon = Icons.Rounded.Settings,
                contentDescription = stringResource(R.string.action_settings),
                selected = selectedTab == BreliNavTab.SETTINGS,
                iconColor = iconColor,
                isDark = isDark,
                onClick = { onSelectTab(BreliNavTab.SETTINGS) },
                modifier = Modifier.weight(1f),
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
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) iconColor else iconColor.copy(alpha = 0.72f),
            modifier = Modifier.size(26.dp),
        )
    }
}
