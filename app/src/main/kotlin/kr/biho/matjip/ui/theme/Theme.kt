package kr.biho.matjip.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

/** darkColorScheme 매핑(DG.md 16항). tertiary 계열은 M3 기본값. */
private val DarkroomColorScheme = darkColorScheme(
    primary = DarkroomColors.Primary,
    onPrimary = DarkroomColors.OnPrimary,
    primaryContainer = DarkroomColors.PrimaryContainer,
    onPrimaryContainer = DarkroomColors.OnPrimaryContainer,
    secondary = DarkroomColors.Secondary,
    onSecondary = DarkroomColors.OnSecondary,
    secondaryContainer = DarkroomColors.SecondaryContainer,
    onSecondaryContainer = DarkroomColors.OnSecondaryContainer,
    background = DarkroomColors.Background,
    onBackground = DarkroomColors.OnSurface,
    surface = DarkroomColors.Background,
    onSurface = DarkroomColors.OnSurface,
    surfaceVariant = DarkroomColors.Surface,
    surfaceContainer = DarkroomColors.Surface,
    surfaceContainerLow = DarkroomColors.Surface,
    surfaceContainerHigh = DarkroomColors.SurfaceHigh,
    surfaceContainerHighest = DarkroomColors.SurfaceHigh,
    onSurfaceVariant = DarkroomColors.OnSurfaceVariant,
    outline = DarkroomColors.Outline,
    outlineVariant = DarkroomColors.OutlineVariant,
    scrim = DarkroomColors.Scrim,
    error = DarkroomColors.Error,
    onError = DarkroomColors.OnError,
    errorContainer = DarkroomColors.ErrorContainer,
    onErrorContainer = DarkroomColors.OnErrorContainer,
    inverseSurface = DarkroomColors.InverseSurface,
    inverseOnSurface = DarkroomColors.InverseOnSurface,
    inversePrimary = DarkroomColors.InversePrimary,
)

/**
 * 앱 테마. 다크 전용이므로 isSystemInDarkTheme()를 보지 않고 항상 이 한 벌을 쓴다.
 * 다이내믹 컬러는 쓰지 않는다(DG.md 16항).
 */
@Composable
fun MatjipTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkroomColorScheme,
        typography = MatjipTypography,
        shapes = MatjipShapes,
        content = content,
    )
}
