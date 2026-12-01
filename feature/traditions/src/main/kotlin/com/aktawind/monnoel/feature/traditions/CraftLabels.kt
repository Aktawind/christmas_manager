package com.aktawind.monnoel.feature.traditions

import androidx.annotation.StringRes
import com.aktawind.monnoel.core.model.CraftCategory

@get:StringRes
internal val CraftCategory.label: Int
    get() = when (this) {
        CraftCategory.DECORATION -> R.string.craft_cat_decoration
        CraftCategory.HANDMADE_GIFT -> R.string.craft_cat_handmade_gift
        CraftCategory.WRAPPING -> R.string.craft_cat_wrapping
        CraftCategory.CARDS -> R.string.craft_cat_cards
        CraftCategory.KIDS -> R.string.craft_cat_kids
        CraftCategory.OTHER -> R.string.craft_cat_other
    }

internal val CraftCategory.emoji: String
    get() = when (this) {
        CraftCategory.DECORATION -> "🎄"
        CraftCategory.HANDMADE_GIFT -> "🎁"
        CraftCategory.WRAPPING -> "🎀"
        CraftCategory.CARDS -> "💌"
        CraftCategory.KIDS -> "🧒"
        CraftCategory.OTHER -> "✂️"
    }
