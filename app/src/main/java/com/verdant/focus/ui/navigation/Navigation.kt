package com.verdant.focus.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.ui.graphics.vector.ImageVector

enum class VerdantTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME("home", "Home", Icons.Rounded.Timer),
    SOUNDS("sounds", "Sounds", Icons.Rounded.GraphicEq),
    PROGRESS("progress", "Progress", Icons.Rounded.Insights),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings)
}
