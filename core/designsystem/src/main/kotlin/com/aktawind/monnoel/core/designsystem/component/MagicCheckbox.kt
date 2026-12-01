package com.aktawind.monnoel.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Checkbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import com.aktawind.monnoel.core.designsystem.theme.LocalFairyAnimations

/**
 * Case à cocher de l'application : quand on la coche, elle rebondit et lance une petite
 * gerbe d'étincelles dorées (sauf si les animations féériques sont coupées).
 */
@Composable
fun MagicCheckbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val animated = LocalFairyAnimations.current
    val scale = remember { Animatable(1f) }
    val previous = remember { booleanArrayOf(checked) }
    LaunchedEffect(checked) {
        if (animated && checked && !previous[0]) {
            scale.animateTo(1.3f, tween(durationMillis = 110))
            scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        }
        previous[0] = checked
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        // Les étincelles débordent de la case sans changer la mise en page.
        SparkleBurst(checked, Modifier.matchParentSize())
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier.scale(scale.value),
        )
    }
}
