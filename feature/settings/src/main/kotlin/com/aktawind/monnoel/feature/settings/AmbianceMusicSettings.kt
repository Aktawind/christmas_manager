package com.aktawind.monnoel.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aktawind.monnoel.core.designsystem.component.GoldStar
import com.aktawind.monnoel.core.designsystem.theme.LocalMonNoelColors
import com.aktawind.monnoel.core.model.Ambiance
import com.aktawind.monnoel.core.model.MusicTrack
import com.aktawind.monnoel.core.model.ThemePreference
import com.aktawind.monnoel.core.ui.DropdownField

/** Un aperçu d'ambiance : le fond, la carte, le bandeau et l'accent (couleurs fixes, pour comparer). */
private data class AmbiancePreview(
    val ambiance: Ambiance,
    val name: Int,
    val description: Int,
    val background: Color,
    val card: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val accent: Color,
    val text: Color,
)

private val previews = listOf(
    AmbiancePreview(
        Ambiance.CLASSIC, R.string.ambiance_classic, R.string.ambiance_classic_subtitle,
        Color(0xFFFBF6EC), Color(0xFFF8F1E4), Color(0xFF1F4D3A), Color(0xFF12301F), Color(0xFFC9A75C), Color(0xFF2B221C),
    ),
    AmbiancePreview(
        Ambiance.NORDIC, R.string.ambiance_nordic, R.string.ambiance_nordic_subtitle,
        Color(0xFFFBFAF7), Color(0xFFF1ECE5), Color(0xFFB4473F), Color(0xFF842E2B), Color(0xFFC49A5E), Color(0xFF2B2420),
    ),
    AmbiancePreview(
        Ambiance.STARRY, R.string.ambiance_starry, R.string.ambiance_starry_subtitle,
        Color(0xFF0E1530), Color(0xFF1A2447), Color(0xFF1F2E66), Color(0xFF0A1128), Color(0xFFE6C66E), Color(0xFFEDF0F8),
    ),
)

/** Sous-écran des réglages : l'ambiance (couleurs) et le mode clair ou sombre. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AmbianceRoute(onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SubScreen(stringResource(R.string.settings_ambiance), onBack) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            previews.forEach { p ->
                AmbianceCard(p, selected = state.ambiance == p.ambiance, onClick = { viewModel.setAmbiance(p.ambiance) })
            }
        }
        val labels = mapOf(
            ThemePreference.SYSTEM to R.string.settings_theme_system,
            ThemePreference.LIGHT to R.string.settings_theme_light,
            ThemePreference.DARK to R.string.settings_theme_dark,
        )
        // La nuit étoilée est toujours sombre : le choix clair / sombre ne la concerne pas.
        val starry = state.ambiance == Ambiance.STARRY
        DropdownField(
            label = stringResource(R.string.settings_theme),
            selected = state.theme,
            options = ThemePreference.entries,
            optionLabel = { stringResource(labels.getValue(it)) },
            onSelect = viewModel::setTheme,
            enabled = !starry,
            modifier = Modifier.fillMaxWidth(),
        )
        if (starry) {
            Text(
                stringResource(R.string.ambiance_starry_always_dark),
                style = MaterialTheme.typography.bodySmall,
                color = LocalMonNoelColors.current.secondaryText,
            )
        }
    }
}

@Composable
private fun AmbianceCard(preview: AmbiancePreview, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalMonNoelColors.current
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(if (selected) 3.dp else 1.dp, if (selected) colors.gold else MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.width(220.dp).semantics {
            role = Role.RadioButton
            this.selected = selected
        },
    ) {
        // Une mini page : le fond, un bandeau étoilé et deux cartes.
        Column(Modifier.fillMaxWidth().background(preview.background).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier.fillMaxWidth().height(56.dp)
                    .background(Brush.verticalGradient(listOf(preview.heroStart, preview.heroEnd)), RoundedCornerShape(12.dp)),
            ) {
                GoldStar(Modifier.align(Alignment.Center), size = 18.dp, color = preview.accent)
                GoldStar(Modifier.align(Alignment.TopStart).padding(8.dp), size = 8.dp, color = preview.accent)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(2) {
                    Box(Modifier.weight(1f).height(34.dp).background(preview.card, RoundedCornerShape(10.dp))) {
                        Box(Modifier.padding(8.dp).size(10.dp).background(preview.accent, CircleShape))
                    }
                }
            }
        }
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                (if (selected) "✓ " else "") + stringResource(preview.name),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
            Text(stringResource(preview.description), style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
        }
    }
}

private val MusicTrack.label: Int
    get() = when (this) {
        MusicTrack.WALTZ -> R.string.music_waltz
        MusicTrack.LULLABY -> R.string.music_lullaby
        MusicTrack.COCOA -> R.string.music_cocoa
    }

private val MusicTrack.description: Int
    get() = when (this) {
        MusicTrack.WALTZ -> R.string.music_waltz_subtitle
        MusicTrack.LULLABY -> R.string.music_lullaby_subtitle
        MusicTrack.COCOA -> R.string.music_cocoa_subtitle
    }

/** Sous-écran des réglages : la petite musique, l'air et le volume (le changement s'entend tout de suite). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicRoute(onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val secondary = LocalMonNoelColors.current.secondaryText
    SubScreen(stringResource(R.string.settings_music), onBack) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.music_enabled), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Switch(checked = state.music, onCheckedChange = viewModel::setMusic)
        }
        DropdownField(
            label = stringResource(R.string.music_track),
            selected = state.musicTrack,
            options = MusicTrack.entries,
            optionLabel = { stringResource(it.label) },
            onSelect = viewModel::setMusicTrack,
            enabled = state.music,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(stringResource(state.musicTrack.description), style = MaterialTheme.typography.bodySmall, color = secondary)
        Text(stringResource(R.string.music_volume), style = MaterialTheme.typography.titleSmall)
        // Le volume suit le doigt, puis il est enregistré quand on lâche.
        var volume by remember(state.musicVolume) { mutableFloatStateOf(state.musicVolume) }
        val volumeLabel = stringResource(R.string.music_volume)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("🔈")
            Slider(
                value = volume,
                onValueChange = {
                    volume = it
                    viewModel.setMusicVolume(it)
                },
                enabled = state.music,
                modifier = Modifier.weight(1f).semantics { contentDescription = volumeLabel },
            )
            Text("🔊")
        }
        Text(stringResource(R.string.music_hint), style = MaterialTheme.typography.bodySmall, color = secondary)
    }
}

/** Le cadre commun des sous-écrans : barre avec retour, contenu centré qui défile. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubScreen(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.settings_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 720.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
        }
    }
}
