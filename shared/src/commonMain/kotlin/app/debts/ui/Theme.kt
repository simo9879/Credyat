package app.debts.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.debts.data.ThemeChoice
import app.debts.presentation.Direction
import app.debts.resources.*
import org.jetbrains.compose.resources.Font

// Values come from design/DESIGN.md.

data class DirectionColors(
    val owedToMe: Color,
    val owedToMeContainer: Color,
    val onOwedToMeContainer: Color,
    val iOwe: Color,
    val iOweContainer: Color,
    val onIOweContainer: Color,
)

private val lightScheme =
    lightColorScheme(
        primary = Color(0xFF133347),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFF2C4A5E),
        onPrimaryContainer = Color(0xFFE5F2FF),
        secondary = Color(0xFF556069),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFD8E4EF),
        onSecondaryContainer = Color(0xFF121D24),
        tertiary = Color(0xFF47290E),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFDCC3),
        onTertiaryContainer = Color(0xFF2E1500),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        background = Color(0xFFFAF9FB),
        onBackground = Color(0xFF1A1C1D),
        surface = Color(0xFFFAF9FB),
        surfaceDim = Color(0xFFDADADB),
        surfaceBright = Color(0xFFFAF9FB),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF4F3F5),
        surfaceContainer = Color(0xFFEEEDEF),
        surfaceContainerHigh = Color(0xFFE9E8E9),
        surfaceContainerHighest = Color(0xFFE3E2E4),
        onSurface = Color(0xFF1A1C1D),
        surfaceVariant = Color(0xFFDEE3E9),
        onSurfaceVariant = Color(0xFF42474C),
        outline = Color(0xFF72787D),
        outlineVariant = Color(0xFFC2C7CD),
        inverseSurface = Color(0xFF2F3032),
        inverseOnSurface = Color(0xFFF1F0F2),
        inversePrimary = Color(0xFFACCAE3),
        scrim = Color(0xFF000000),
    )

private val lightDirections =
    DirectionColors(
        Color(0xFF1E5E3E),
        Color(0xFFE2F0E8),
        Color(0xFF14432C),
        Color(0xFF9A3F20),
        Color(0xFFFBEAE3),
        Color(0xFF6E2A12),
    )

private val darkScheme =
    darkColorScheme(
        primary = Color(0xFFACCAE3),
        onPrimary = Color(0xFF133346),
        primaryContainer = Color(0xFF2C4A5E),
        onPrimaryContainer = Color(0xFFE5F2FF),
        secondary = Color(0xFFBDC8D2),
        onSecondary = Color(0xFF27323A),
        secondaryContainer = Color(0xFF3D4851),
        onSecondaryContainer = Color(0xFFE7F2FD),
        tertiary = Color(0xFFEEBD97),
        onTertiary = Color(0xFF47290E),
        tertiaryContainer = Color(0xFF613F22),
        onTertiaryContainer = Color(0xFFFFDCC3),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        background = Color(0xFF121315),
        onBackground = Color(0xFFE3E2E4),
        surface = Color(0xFF121315),
        surfaceDim = Color(0xFF121315),
        surfaceBright = Color(0xFF38393B),
        surfaceContainerLowest = Color(0xFF0D0E10),
        surfaceContainerLow = Color(0xFF1A1C1D),
        surfaceContainer = Color(0xFF1E2021),
        surfaceContainerHigh = Color(0xFF292A2C),
        surfaceContainerHighest = Color(0xFF343536),
        onSurface = Color(0xFFE3E2E4),
        surfaceVariant = Color(0xFF42474C),
        onSurfaceVariant = Color(0xFFC2C7CD),
        outline = Color(0xFF8C9196),
        outlineVariant = Color(0xFF42474C),
        inverseSurface = Color(0xFFE3E2E4),
        inverseOnSurface = Color(0xFF2F3032),
        inversePrimary = Color(0xFF446277),
        scrim = Color(0xFF000000),
    )

private val darkDirections =
    DirectionColors(
        Color(0xFF8AD4AB),
        Color(0xFF174B31),
        Color(0xFFCBEED9),
        Color(0xFFF4B097),
        Color(0xFF6E2A12),
        Color(0xFFFBEAE3),
    )

val LocalDirectionColors = staticCompositionLocalOf { lightDirections }
val LocalDark = staticCompositionLocalOf { false }
val LocalMono = staticCompositionLocalOf { TextStyle() }

val SmallShape = RoundedCornerShape(8.dp)
val MediumShape = RoundedCornerShape(12.dp)
val LargeShape = RoundedCornerShape(16.dp)
val SheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

@Composable
fun directionColor(direction: Direction): Color =
    when (direction) {
        Direction.OwesMe -> LocalDirectionColors.current.owedToMe
        Direction.IOwe -> LocalDirectionColors.current.iOwe
        Direction.Settled -> MaterialTheme.colorScheme.onSurfaceVariant
    }

/** Background of lists and cards. In dark mode the design raises them above the page. */
val ColorScheme.listSurface
    @Composable get() = if (LocalDark.current) surfaceContainerLow else surfaceContainerLowest
val ColorScheme.listSurfaceMuted
    @Composable get() = if (LocalDark.current) surfaceContainer else surfaceContainerLow

@Composable
fun isDark(choice: ThemeChoice) =
    when (choice) {
        ThemeChoice.System -> isSystemInDarkTheme()
        ThemeChoice.Light -> false
        ThemeChoice.Dark -> true
    }

@Composable
fun DebtsTheme(dark: Boolean, content: @Composable () -> Unit) {
    val display = FontFamily(Font(Res.font.madefor_semibold, FontWeight.SemiBold))
    val body =
        FontFamily(
            Font(Res.font.instrument_regular, FontWeight.Normal),
            Font(Res.font.instrument_medium, FontWeight.Medium),
            Font(Res.font.instrument_semibold, FontWeight.SemiBold),
        )
    val mono = FontFamily(Font(Res.font.spline_mono_medium, FontWeight.Medium))

    fun style(
        family: FontFamily,
        weight: FontWeight,
        size: Int,
        line: Int,
        spacing: TextUnit = 0.em,
    ) =
        TextStyle(
            fontFamily = family,
            fontWeight = weight,
            fontSize = size.sp,
            lineHeight = line.sp,
            letterSpacing = spacing,
            fontFeatureSettings = "tnum",
        )

    val typography =
        Typography(
            displayLarge = style(display, FontWeight.SemiBold, 40, 48, (-0.5).sp),
            displayMedium = style(display, FontWeight.SemiBold, 32, 40, (-0.25).sp),
            headlineLarge = style(display, FontWeight.SemiBold, 28, 36, (-0.2).sp),
            headlineMedium = style(display, FontWeight.SemiBold, 22, 28),
            titleLarge = style(body, FontWeight.SemiBold, 18, 24),
            titleMedium = style(body, FontWeight.SemiBold, 16, 22),
            bodyLarge = style(body, FontWeight.Normal, 16, 24),
            bodyMedium = style(body, FontWeight.Normal, 14, 20),
            labelLarge = style(body, FontWeight.SemiBold, 14, 20, 0.1.sp),
            labelMedium = style(body, FontWeight.SemiBold, 12, 16, 0.2.sp),
            labelSmall = style(body, FontWeight.Medium, 12, 16, 0.2.sp),
        )
    MaterialTheme(colorScheme = if (dark) darkScheme else lightScheme, typography = typography) {
        CompositionLocalProvider(
            LocalDirectionColors provides if (dark) darkDirections else lightDirections,
            LocalDark provides dark,
            LocalMono provides style(mono, FontWeight.Medium, 12, 16),
            content = content,
        )
    }
}
