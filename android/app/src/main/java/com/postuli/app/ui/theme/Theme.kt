package com.postuli.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = BleuClair,
    onPrimary = SurBleuClair,
    primaryContainer = BleuConteneurClair,
    onPrimaryContainer = SurBleuConteneurClair,
    secondary = AmbreClair,
    onSecondary = SurAmbreClair,
    secondaryContainer = AmbreConteneurClair,
    onSecondaryContainer = SurAmbreConteneurClair,
    tertiary = AmbreClair,
    onTertiary = SurAmbreClair,
    tertiaryContainer = AmbreConteneurClair,
    onTertiaryContainer = SurAmbreConteneurClair,
    background = FondClair,
    onBackground = SurFondClair,
    surface = FondClair,
    onSurface = SurFondClair,
    surfaceVariant = SurfaceVarianteClair,
    onSurfaceVariant = SurSurfaceVarianteClair,
    outline = ContourClair,
    error = ErreurClair,
    surfaceContainerLowest = ConteneurPlusBasClair,
    surfaceContainerLow = ConteneurBasClair,
    surfaceContainer = ConteneurClair,
    surfaceContainerHigh = ConteneurHautClair,
    surfaceContainerHighest = ConteneurPlusHautClair
)

private val DarkColorScheme = darkColorScheme(
    primary = BleuSombre,
    onPrimary = SurBleuSombre,
    primaryContainer = BleuConteneurSombre,
    onPrimaryContainer = SurBleuConteneurSombre,
    secondary = AmbreSombre,
    onSecondary = SurAmbreSombre,
    secondaryContainer = AmbreConteneurSombre,
    onSecondaryContainer = SurAmbreConteneurSombre,
    tertiary = AmbreSombre,
    onTertiary = SurAmbreSombre,
    tertiaryContainer = AmbreConteneurSombre,
    onTertiaryContainer = SurAmbreConteneurSombre,
    background = FondSombre,
    onBackground = SurFondSombre,
    surface = FondSombre,
    onSurface = SurFondSombre,
    surfaceVariant = SurfaceVarianteSombre,
    onSurfaceVariant = SurSurfaceVarianteSombre,
    outline = ContourSombre,
    error = ErreurSombre,
    onError = SurErreurSombre,
    surfaceContainerLowest = ConteneurPlusBasSombre,
    surfaceContainerLow = ConteneurBasSombre,
    surfaceContainer = ConteneurSombre,
    surfaceContainerHigh = ConteneurHautSombre,
    surfaceContainerHighest = ConteneurPlusHautSombre
)

/**
 * Thème Postuli (Material 3), clair ou sombre selon le téléphone. Les couleurs dynamiques d'Android 12+
 * (tirées du fond d'écran) ne sont pas utilisées : l'application garde les couleurs de son logo.
 */
@Composable
fun PostuliTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content
    )
}
