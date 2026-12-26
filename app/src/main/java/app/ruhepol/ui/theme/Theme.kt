package app.ruhepol.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ruhepol.data.ThemeMode

/*
 * Gestaltung: ruhig, warm, kontrastreich genug (WCAG AA), aber ohne grelles Weiss oder
 * reines Schwarz. Grelles Licht kann bei Migräne schmerzen, deshalb ist "Hell" ein
 * warmes Papierweiss und "Dunkel" ein tiefes Blaugrau. Der Ruhemodus dimmt zusätzlich.
 */
private val Light = lightColorScheme(
    primary = Color(0xFF3F5E57), onPrimary = Color(0xFFF7F5F0),
    primaryContainer = Color(0xFFD5E4DF), onPrimaryContainer = Color(0xFF13302A),
    secondary = Color(0xFF6E6A8E), onSecondary = Color(0xFFF7F5F0),
    secondaryContainer = Color(0xFFE5E2F1), onSecondaryContainer = Color(0xFF26233F),
    tertiary = Color(0xFF8A6A4F), tertiaryContainer = Color(0xFFF1E2D3), onTertiaryContainer = Color(0xFF3A2614),
    background = Color(0xFFF4F1EC), onBackground = Color(0xFF1A1D20),
    surface = Color(0xFFF4F1EC), onSurface = Color(0xFF1A1D20),
    surfaceVariant = Color(0xFFE6E2DB), onSurfaceVariant = Color(0xFF44484B),
    surfaceContainerLowest = Color(0xFFFBF9F6), surfaceContainerLow = Color(0xFFF8F5F1),
    surfaceContainer = Color(0xFFF0ECE6), surfaceContainerHigh = Color(0xFFEAE6E0), surfaceContainerHighest = Color(0xFFE4E0D9),
    outline = Color(0xFF8E9294), outlineVariant = Color(0xFFD3CFC8),
    error = Color(0xFFA2484F), errorContainer = Color(0xFFF6DADC),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF9EC2B8), onPrimary = Color(0xFF0E2B25),
    primaryContainer = Color(0xFF29453F), onPrimaryContainer = Color(0xFFD0E5DE),
    secondary = Color(0xFFC0BBDF), onSecondary = Color(0xFF29254A),
    secondaryContainer = Color(0xFF3B3858), onSecondaryContainer = Color(0xFFE3DFF8),
    tertiary = Color(0xFFDDBFA3), tertiaryContainer = Color(0xFF4C3826), onTertiaryContainer = Color(0xFFF4E2D0),
    background = Color(0xFF14181A), onBackground = Color(0xFFECEDEA),
    surface = Color(0xFF14181A), onSurface = Color(0xFFECEDEA),
    surfaceVariant = Color(0xFF2A3033), onSurfaceVariant = Color(0xFFC3C8C9),
    surfaceContainerLowest = Color(0xFF0F1214), surfaceContainerLow = Color(0xFF181C1F),
    surfaceContainer = Color(0xFF1C2124), surfaceContainerHigh = Color(0xFF22282B), surfaceContainerHighest = Color(0xFF2A3033),
    outline = Color(0xFF7A8183), outlineVariant = Color(0xFF353C3F),
    error = Color(0xFFE5A4A9), errorContainer = Color(0xFF5A2A2F),
)

/** Ruhemodus: sehr gedämpft, wenig Kontrastspitzen – für Tage mit Migräne oder Lichtempfindlichkeit. */
private val Calm = darkColorScheme(
    primary = Color(0xFF7FA097), onPrimary = Color(0xFF0E1F1B),
    primaryContainer = Color(0xFF243630), onPrimaryContainer = Color(0xFFB4C9C2),
    secondary = Color(0xFF9C98B8), onSecondary = Color(0xFF1E1B33),
    secondaryContainer = Color(0xFF2C2A40), onSecondaryContainer = Color(0xFFC3BFD8),
    tertiary = Color(0xFFB59C86), tertiaryContainer = Color(0xFF3A2D22), onTertiaryContainer = Color(0xFFD6C5B4),
    background = Color(0xFF101315), onBackground = Color(0xFFCFD1CD),
    surface = Color(0xFF101315), onSurface = Color(0xFFCFD1CD),
    surfaceVariant = Color(0xFF22282A), onSurfaceVariant = Color(0xFFA8ADAE),
    surfaceContainerLowest = Color(0xFF0C0F10), surfaceContainerLow = Color(0xFF131719),
    surfaceContainer = Color(0xFF161B1D), surfaceContainerHigh = Color(0xFF1B2023), surfaceContainerHighest = Color(0xFF22282A),
    outline = Color(0xFF5E6466), outlineVariant = Color(0xFF2A3033),
    error = Color(0xFFC08A8E), errorContainer = Color(0xFF452428),
)

/** Hoher Kontrast: fast reines Schwarz/Weiss, kräftige Akzente (für Sehschwäche, helles Licht draussen). */
private val HcLight = lightColorScheme(
    primary = Color(0xFF00473C), onPrimary = Color.White,
    primaryContainer = Color(0xFFB8EDE0), onPrimaryContainer = Color.Black,
    secondary = Color(0xFF2E2766), onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCD8FF), onSecondaryContainer = Color.Black,
    tertiary = Color(0xFF5A3410), tertiaryContainer = Color(0xFFFFDDBE), onTertiaryContainer = Color.Black,
    background = Color.White, onBackground = Color.Black,
    surface = Color.White, onSurface = Color.Black,
    surfaceVariant = Color(0xFFE8E8E8), onSurfaceVariant = Color(0xFF1F1F1F),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF2F2F2),
    surfaceContainer = Color(0xFFEDEDED), surfaceContainerHigh = Color(0xFFE3E3E3), surfaceContainerHighest = Color(0xFFD9D9D9),
    outline = Color(0xFF000000), outlineVariant = Color(0xFF5C5C5C),
    error = Color(0xFF8C0009), errorContainer = Color(0xFFFFDAD6),
)
private val HcDark = darkColorScheme(
    primary = Color(0xFF8FF5DD), onPrimary = Color.Black,
    primaryContainer = Color(0xFF00382F), onPrimaryContainer = Color.White,
    secondary = Color(0xFFD9D4FF), onSecondary = Color.Black,
    secondaryContainer = Color(0xFF2A2456), onSecondaryContainer = Color.White,
    tertiary = Color(0xFFFFD2A8), tertiaryContainer = Color(0xFF4A2A0C), onTertiaryContainer = Color.White,
    background = Color.Black, onBackground = Color.White,
    surface = Color.Black, onSurface = Color.White,
    surfaceVariant = Color(0xFF1E1E1E), onSurfaceVariant = Color(0xFFEAEAEA),
    surfaceContainerLowest = Color.Black, surfaceContainerLow = Color(0xFF121212),
    surfaceContainer = Color(0xFF181818), surfaceContainerHigh = Color(0xFF222222), surfaceContainerHighest = Color(0xFF2C2C2C),
    outline = Color.White, outlineVariant = Color(0xFFAAAAAA),
    error = Color(0xFFFFB4AB), errorContainer = Color(0xFF690005),
)

/** Katzen-Stil (hell): cremefarbener Grund, Akzente in Katzenschwarz und Bernstein wie ihre Augen. */
private val CatLight = lightColorScheme(
    primary = Color(0xFF221E1B), onPrimary = Color(0xFFFFF8EC),
    primaryContainer = Color(0xFFEFE4D2), onPrimaryContainer = Color(0xFF221E1B),
    secondary = Color(0xFF7A5A10), onSecondary = Color(0xFFFFF8EC),
    secondaryContainer = Color(0xFFF7E4B0), onSecondaryContainer = Color(0xFF2E2100),
    tertiary = Color(0xFF8E4A57), onTertiary = Color(0xFFFFF8EC),
    tertiaryContainer = Color(0xFFF8DCE1), onTertiaryContainer = Color(0xFF3A1019),
    background = Color(0xFFFCF7EE), onBackground = Color(0xFF1E1B18),
    surface = Color(0xFFFCF7EE), onSurface = Color(0xFF1E1B18),
    surfaceVariant = Color(0xFFEFE7DA), onSurfaceVariant = Color(0xFF4A443D),
    surfaceContainerLowest = Color(0xFFFFFCF6), surfaceContainerLow = Color(0xFFFAF4EA),
    surfaceContainer = Color(0xFFF5EEE2), surfaceContainerHigh = Color(0xFFF0E8DB), surfaceContainerHighest = Color(0xFFEAE1D3),
    outline = Color(0xFF8C8478), outlineVariant = Color(0xFFDDD3C4),
    error = Color(0xFFA2484F), errorContainer = Color(0xFFF6DADC),
)

/** Katzen-Stil (dunkel): warmes Katzenschwarz, Akzente in Bernstein wie ihre Augen. */
private val CatDark = darkColorScheme(
    primary = Color(0xFFF2C26B), onPrimary = Color(0xFF2A1E00),
    primaryContainer = Color(0xFF3A3020), onPrimaryContainer = Color(0xFFF7E4B0),
    secondary = Color(0xFFE0C9A6), onSecondary = Color(0xFF2B2216),
    secondaryContainer = Color(0xFF332A1F), onSecondaryContainer = Color(0xFFF3E6D2),
    tertiary = Color(0xFFE6B3BC), onTertiary = Color(0xFF3A1019),
    tertiaryContainer = Color(0xFF4A2A31), onTertiaryContainer = Color(0xFFF8DCE1),
    background = Color(0xFF141210), onBackground = Color(0xFFEDE4D8),
    surface = Color(0xFF141210), onSurface = Color(0xFFEDE4D8),
    surfaceVariant = Color(0xFF2A2620), onSurfaceVariant = Color(0xFFCFC5B7),
    surfaceContainerLowest = Color(0xFF0E0C0B), surfaceContainerLow = Color(0xFF1A1714),
    surfaceContainer = Color(0xFF1E1B17), surfaceContainerHigh = Color(0xFF25211C), surfaceContainerHighest = Color(0xFF2E2923),
    outline = Color(0xFF8E8578), outlineVariant = Color(0xFF3B352D),
    error = Color(0xFFF2B8B5), errorContainer = Color(0xFF5C2228),
)

/** true im Katzen-Stil: Startseite zeigt Fotos der Katze und Pfoten-Symbole. */
val LocalCatStyle = staticCompositionLocalOf { false }

/** Belastungsfarben (Kalender, Jahresansicht): gedämpft, auch für Farbsehschwäche gut unterscheidbar (Helligkeitsstufen). */
data class BurdenColors(val none: Color, val mild: Color, val moderate: Color, val strong: Color, val empty: Color) {
    fun of(level: Int?) = when (level) { null -> empty; 0 -> none; 1 -> mild; 2 -> moderate; else -> strong }
}

val LocalBurden = staticCompositionLocalOf { BurdenColors(Color.Gray, Color.Gray, Color.Gray, Color.Gray, Color.LightGray) }
val LocalReduceMotion = staticCompositionLocalOf { false }

private fun typography(scale: Float): Typography {
    val f = FontFamily.Default
    fun st(size: Int, weight: FontWeight = FontWeight.Normal, lh: Float = 1.4f, ls: Float = 0f) =
        TextStyle(fontFamily = f, fontWeight = weight, fontSize = (size * scale).sp, lineHeight = (size * scale * lh).sp, letterSpacing = ls.sp)
    return Typography(
        displaySmall = st(34, FontWeight.Light, 1.2f, -0.5f),
        headlineLarge = st(30, FontWeight.Light, 1.25f, -0.3f),
        headlineMedium = st(26, FontWeight.Normal, 1.25f, -0.2f),
        headlineSmall = st(22, FontWeight.Normal, 1.3f),
        titleLarge = st(20, FontWeight.Medium, 1.3f),
        titleMedium = st(17, FontWeight.Medium, 1.35f, 0.1f),
        titleSmall = st(15, FontWeight.Medium, 1.35f, 0.1f),
        bodyLarge = st(17, lh = 1.5f),
        bodyMedium = st(15, lh = 1.5f),
        bodySmall = st(13, lh = 1.45f),
        labelLarge = st(15, FontWeight.Medium, 1.3f, 0.2f),
        labelMedium = st(13, FontWeight.Medium, 1.3f, 0.3f),
        labelSmall = st(12, FontWeight.Medium, 1.3f, 0.3f),
    )
}

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp), large = RoundedCornerShape(24.dp), extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun RuhepolTheme(mode: ThemeMode, calm: Boolean, largeText: Boolean, highContrast: Boolean = false, content: @Composable () -> Unit) {
    val dark = when (mode) { ThemeMode.SYSTEM -> isSystemInDarkTheme(); ThemeMode.LIGHT, ThemeMode.CAT -> false; ThemeMode.DARK, ThemeMode.CAT_DARK -> true }
    val cat = mode == ThemeMode.CAT || mode == ThemeMode.CAT_DARK
    val scheme: ColorScheme = when { highContrast && dark -> HcDark; highContrast -> HcLight; calm -> Calm; cat && dark -> CatDark; dark -> Dark; cat -> CatLight; else -> Light }
    // "Animationen entfernen" in den Android-Einstellungen wird respektiert
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val systemNoAnim = androidx.compose.runtime.remember {
        android.provider.Settings.Global.getFloat(ctx.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val burden = when {
        calm -> BurdenColors(Color(0xFF3E5A52), Color(0xFF6B6045), Color(0xFF6E5040), Color(0xFF64414A), Color(0xFF1C2124))
        dark -> BurdenColors(Color(0xFF4F7A6E), Color(0xFF9C8752), Color(0xFFA9714F), Color(0xFF9A5A69), Color(0xFF23292C))
        else -> BurdenColors(Color(0xFFB9D3C8), Color(0xFFE6CF94), Color(0xFFDDA47E), Color(0xFFB97A86), Color(0xFFE8E4DE))
    }
    CompositionLocalProvider(LocalBurden provides burden, LocalReduceMotion provides (calm || systemNoAnim), LocalCatStyle provides (cat && !calm)) {
        MaterialTheme(colorScheme = scheme, typography = typography(if (largeText) 1.15f else 1f), shapes = AppShapes, content = content)
    }
}
