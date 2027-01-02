package com.example.alivetasks.widget

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alivetasks.data.repository.SettingsRepository
import com.example.alivetasks.ui.common.GlassAppearance
import com.example.alivetasks.ui.common.rememberWallpaper
import com.example.alivetasks.ui.theme.AliveTasksTheme
import com.example.alivetasks.ui.theme.ThemePreference

@Composable
internal fun WidgetPickerTheme(settings: SettingsRepository, content: @Composable () -> Unit) {
    val theme by settings.themePreferenceFlow.collectAsStateWithLifecycle()
    val wallpaper by settings.homeWallpaper.collectAsStateWithLifecycle()
    val glassBackground by settings.glassBackground.collectAsStateWithLifecycle()
    AliveTasksTheme(themePreferenceString = theme) {
        val glass = theme == ThemePreference.GLASS.value
        val finish by settings.glassFinish.collectAsStateWithLifecycle()
        val opacity by settings.wallpaperOpacity.collectAsStateWithLifecycle()
        val overlayGlassFinish by settings.overlayGlassFinish.collectAsStateWithLifecycle()
        val overlayWallpaperOpacity by settings.overlayWallpaperOpacity.collectAsStateWithLifecycle()
        val image = rememberWallpaper(wallpaper.takeIf { glass })
        GlassAppearance(
            enabled = glass, background = glassBackground,
            wallpaper = image, wallpaperSelected = wallpaper != null,
            finish = finish, opacity = opacity,
            overlayFinish = overlayGlassFinish, overlayOpacity = overlayWallpaperOpacity,
            content = content
        )
    }
}
