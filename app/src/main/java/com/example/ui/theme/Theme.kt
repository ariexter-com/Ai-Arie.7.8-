package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.model.AppThemeId

val ArieShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ArieAiTheme(
    themeId: AppThemeId = AppThemeId.BLENDER_STUDIO,
    content: @Composable () -> Unit
) {
    val colorScheme = colorSchemeForTheme(themeId)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !themeId.isDark
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !themeId.isDark
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ArieTypography,
        shapes = ArieShapes,
        content = content
    )
}
