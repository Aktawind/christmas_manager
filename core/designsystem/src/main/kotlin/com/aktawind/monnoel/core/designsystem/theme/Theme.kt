package com.aktawind.monnoel.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.aktawind.monnoel.core.model.Ambiance

private val LightColors: ColorScheme = lightColorScheme(
    primary = FirGreen,
    onPrimary = Ivory,
    primaryContainer = SageLight,
    onPrimaryContainer = FirGreenDark,
    secondary = Sage,
    onSecondary = Ink,
    secondaryContainer = SageLight,
    onSecondaryContainer = FirGreenDark,
    tertiary = Champagne,
    onTertiary = Ink,
    tertiaryContainer = ChampagneLight,
    onTertiaryContainer = Ink,
    error = Burgundy,
    onError = Ivory,
    errorContainer = BurgundyLight,
    onErrorContainer = Burgundy,
    background = Ivory,
    onBackground = Ink,
    surface = Ivory,
    onSurface = Ink,
    surfaceVariant = Cream,
    onSurfaceVariant = Hazelnut,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8F1E4),
    surfaceContainer = Cream,
    surfaceContainerHigh = Color(0xFFEDE3D2),
    surfaceContainerHighest = Color(0xFFE7DCC8),
    outline = Color(0xFFB9A58F),
    outlineVariant = Color(0xFFE2D5C0),
)

private val DarkColors: ColorScheme = darkColorScheme(
    primary = PineLight,
    onPrimary = FirGreenDark,
    primaryContainer = FirGreen,
    onPrimaryContainer = Cream,
    secondary = Sage,
    onSecondary = NightGreen,
    secondaryContainer = SageNight,
    onSecondaryContainer = Cream,
    tertiary = ChampagneNight,
    onTertiary = Ink,
    tertiaryContainer = Color(0xFF5A4721),
    onTertiaryContainer = ChampagneLight,
    error = BurgundyNight,
    onError = Color(0xFF4A0E17),
    errorContainer = Color(0xFF5E1621),
    onErrorContainer = BurgundyLight,
    background = NightGreen,
    onBackground = Cream,
    surface = NightGreen,
    onSurface = Cream,
    surfaceVariant = NightSurfaceHigh,
    onSurfaceVariant = HazelnutNight,
    surfaceContainerLowest = Color(0xFF0B1812),
    surfaceContainerLow = NightSurface,
    surfaceContainer = NightSurface,
    surfaceContainerHigh = NightSurfaceHigh,
    surfaceContainerHighest = Color(0xFF263F31),
    outline = Color(0xFF6E8574),
    outlineVariant = Color(0xFF2E4636),
)

/** Scandinave, clair : blanc neige, bois clair, rouge doux. */
private val NordicLight: ColorScheme = lightColorScheme(
    primary = Color(0xFFA8373A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF6DCD8),
    onPrimaryContainer = Color(0xFF5E1B1D),
    secondary = Color(0xFFB98F63),
    onSecondary = Color(0xFF2B2420),
    secondaryContainer = Color(0xFFF1E4D3),
    onSecondaryContainer = Color(0xFF4A3622),
    tertiary = Color(0xFFC49A5E),
    onTertiary = Color(0xFF2B2420),
    tertiaryContainer = Color(0xFFF4E7D1),
    onTertiaryContainer = Color(0xFF3E2E18),
    error = Color(0xFF8E2430),
    onError = Color.White,
    errorContainer = Color(0xFFF6D9DC),
    onErrorContainer = Color(0xFF8E2430),
    background = Color(0xFFFBFAF7),
    onBackground = Color(0xFF2B2420),
    surface = Color(0xFFFBFAF7),
    onSurface = Color(0xFF2B2420),
    surfaceVariant = Color(0xFFF1ECE5),
    onSurfaceVariant = Color(0xFF7A6656),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF6F2EC),
    surfaceContainer = Color(0xFFF1ECE5),
    surfaceContainerHigh = Color(0xFFEAE3DA),
    surfaceContainerHighest = Color(0xFFE3DACE),
    outline = Color(0xFFBBA894),
    outlineVariant = Color(0xFFE4DBD0),
)

/** Scandinave, sombre : bois sombre et braises. */
private val NordicDark: ColorScheme = darkColorScheme(
    primary = Color(0xFFEFA59D),
    onPrimary = Color(0xFF4A1416),
    primaryContainer = Color(0xFF7A2A2C),
    onPrimaryContainer = Color(0xFFFBE3DF),
    secondary = Color(0xFFD2B08A),
    onSecondary = Color(0xFF2E2116),
    secondaryContainer = Color(0xFF4A3828),
    onSecondaryContainer = Color(0xFFF1E4D3),
    tertiary = Color(0xFFE0BD82),
    onTertiary = Color(0xFF2B2420),
    tertiaryContainer = Color(0xFF5A4424),
    onTertiaryContainer = Color(0xFFF4E7D1),
    error = Color(0xFFF2A3AB),
    onError = Color(0xFF4A0E17),
    errorContainer = Color(0xFF5E1621),
    onErrorContainer = Color(0xFFF6D9DC),
    background = Color(0xFF1E1A18),
    onBackground = Color(0xFFF3ECE3),
    surface = Color(0xFF1E1A18),
    onSurface = Color(0xFFF3ECE3),
    surfaceVariant = Color(0xFF332C28),
    onSurfaceVariant = Color(0xFFCDBBA8),
    surfaceContainerLowest = Color(0xFF151210),
    surfaceContainerLow = Color(0xFF262120),
    surfaceContainer = Color(0xFF2A2422),
    surfaceContainerHigh = Color(0xFF332C28),
    surfaceContainerHighest = Color(0xFF3D3530),
    outline = Color(0xFF8A7868),
    outlineVariant = Color(0xFF433A34),
)

/** Nuit étoilée (toujours sombre) : bleu nuit, argent et or. */
private val StarryNight: ColorScheme = darkColorScheme(
    primary = Color(0xFFB7C8F2),
    onPrimary = Color(0xFF0F1A3A),
    primaryContainer = Color(0xFF2B3B70),
    onPrimaryContainer = Color(0xFFE3E9FA),
    secondary = Color(0xFFC6CCDA),
    onSecondary = Color(0xFF1A2140),
    secondaryContainer = Color(0xFF2E3758),
    onSecondaryContainer = Color(0xFFE6E9F2),
    tertiary = Color(0xFFE6C66E),
    onTertiary = Color(0xFF2A2210),
    tertiaryContainer = Color(0xFF574719),
    onTertiaryContainer = Color(0xFFF6E7BE),
    error = Color(0xFFF2A3AB),
    onError = Color(0xFF4A0E17),
    errorContainer = Color(0xFF5E1621),
    onErrorContainer = Color(0xFFF6D9DC),
    background = Color(0xFF0E1530),
    onBackground = Color(0xFFEDF0F8),
    surface = Color(0xFF0E1530),
    onSurface = Color(0xFFEDF0F8),
    surfaceVariant = Color(0xFF232D52),
    onSurfaceVariant = Color(0xFFB4BCD3),
    surfaceContainerLowest = Color(0xFF090F24),
    surfaceContainerLow = Color(0xFF151E40),
    surfaceContainer = Color(0xFF1A2447),
    surfaceContainerHigh = Color(0xFF232D52),
    surfaceContainerHighest = Color(0xFF2C375E),
    outline = Color(0xFF7480A3),
    outlineVariant = Color(0xFF2E3A62),
)

/** Couleurs « magiques » hors du schéma Material. */
@Immutable
data class MonNoelExtraColors(
    val gold: Color,
    val burgundy: Color,
    val secondaryText: Color,
    /** Barre d'un budget dépassé : un or plus orangé, sans autre message (aucune pression). */
    val overBudget: Color = Color(0xFFC0691E),
    /** « C'est bon » : tous les cadeaux d'une personne sont trouvés (coche et contour verts). */
    val success: Color = Color(0xFF2E8B57),
    /** Les grands bandeaux (compte à rebours, comptes, couverture) : leur dégradé et leur texte. */
    val heroStart: Color = FirGreen,
    val heroEnd: Color = FirGreenDark,
    val onHero: Color = Ivory,
)

val LocalMonNoelColors = staticCompositionLocalOf {
    MonNoelExtraColors(gold = Champagne, burgundy = Burgundy, secondaryText = Hazelnut)
}

@Composable
fun MonNoelTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    fairyAnimations: Boolean = true,
    ambiance: Ambiance = Ambiance.CLASSIC,
    content: @Composable () -> Unit,
) {
    val night = MonNoelExtraColors(
        gold = ChampagneNight,
        burgundy = BurgundyNight,
        secondaryText = HazelnutNight,
        overBudget = Color(0xFFE59A50),
        success = Color(0xFF5BC489),
    )
    val (scheme, extra) = when (ambiance) {
        Ambiance.CLASSIC -> if (darkTheme) {
            DarkColors to night
        } else {
            LightColors to MonNoelExtraColors(gold = Champagne, burgundy = Burgundy, secondaryText = Hazelnut)
        }
        Ambiance.NORDIC -> if (darkTheme) {
            NordicDark to night.copy(
                gold = Color(0xFFE0BD82),
                secondaryText = Color(0xFFCDBBA8),
                heroStart = Color(0xFF6E2A2A),
                heroEnd = Color(0xFF3E1A19),
                onHero = Color(0xFFFBF3EA),
            )
        } else {
            NordicLight to MonNoelExtraColors(
                gold = Color(0xFFC49A5E),
                burgundy = Color(0xFF8E2430),
                secondaryText = Color(0xFF7A6656),
                heroStart = Color(0xFFB4473F),
                heroEnd = Color(0xFF842E2B),
                onHero = Color(0xFFFFFAF3),
            )
        }
        // La nuit étoilée est toujours sombre.
        Ambiance.STARRY -> StarryNight to night.copy(
            gold = Color(0xFFE6C66E),
            secondaryText = Color(0xFFB4BCD3),
            heroStart = Color(0xFF1F2E66),
            heroEnd = Color(0xFF0A1128),
            onHero = Color(0xFFF4F1E6),
        )
    }
    CompositionLocalProvider(
        LocalMonNoelColors provides extra,
        LocalFairyAnimations provides fairyAnimations,
        LocalAmbiance provides ambiance,
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = MonNoelTypography,
            shapes = MonNoelShapes,
            content = content,
        )
    }
}

/** L'ambiance en cours (la nuit étoilée ajoute de petites étoiles). */
val LocalAmbiance = staticCompositionLocalOf { Ambiance.CLASSIC }

/** Neige et étincelles autorisées (réglage « Animations féériques » et réglage d'Android). */
val LocalFairyAnimations = androidx.compose.runtime.staticCompositionLocalOf { true }
