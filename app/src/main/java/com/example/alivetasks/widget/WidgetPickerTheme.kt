package com.example.alivetasks.widget

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.data.repository.SettingsRepository
import com.example.alivetasks.ui.common.LocalGlassBackground
import com.example.alivetasks.ui.common.LocalGlassWallpaper
import com.example.alivetasks.ui.common.LocalGlassWallpaperSelected
import com.example.alivetasks.ui.common.LocalWallpaperOpacity
import com.example.alivetasks.ui.common.LocalOverlayGlassFinish
import com.example.alivetasks.ui.common.LocalOverlayWallpaperOpacity
import com.example.alivetasks.ui.common.rememberWallpaper
import com.example.alivetasks.ui.common.useDarkGlass
import com.example.alivetasks.ui.common.LocalHomeGlass
import com.example.alivetasks.ui.theme.AliveTasksTheme
import com.example.alivetasks.ui.theme.LocalDarkAppearance
import com.example.alivetasks.ui.theme.ThemePreference

@Composable
internal fun WidgetPickerTheme(settings: SettingsRepository, content: @Composable () -> Unit) {
    val theme by settings.themePreferenceFlow.collectAsStateWithLifecycle()
    val wallpaper by settings.homeWallpaper.collectAsStateWithLifecycle()
    val glassBackground by settings.glassBackground.collectAsStateWithLifecycle()
    AliveTasksTheme(themePreferenceString = theme) {
        val glass = theme == ThemePreference.GLASS.value
        val opacity by settings.wallpaperOpacity.collectAsStateWithLifecycle()
        val overlayGlassFinish by settings.overlayGlassFinish.collectAsStateWithLifecycle()
        val overlayWallpaperOpacity by settings.overlayWallpaperOpacity.collectAsStateWithLifecycle()
        val image = rememberWallpaper(wallpaper.takeIf { glass })
        CompositionLocalProvider(
            LocalHomeGlass provides glass,
            LocalGlassWallpaper provides image,
            LocalGlassWallpaperSelected provides (wallpaper != null),
            LocalWallpaperOpacity provides opacity,
            LocalGlassBackground provides glassBackground,
            LocalOverlayGlassFinish provides overlayGlassFinish,
            LocalOverlayWallpaperOpacity provides overlayWallpaperOpacity,
            LocalDarkAppearance provides if (glass) useDarkGlass(image, opacity, fallbackDark = wallpaper != null || glassBackground.dark) else LocalDarkAppearance.current,
            content = content
        )
    }
}
