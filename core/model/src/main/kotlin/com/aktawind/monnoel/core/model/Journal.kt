package com.aktawind.monnoel.core.model

import java.time.Instant
import java.time.LocalDate

/** Un moment du journal de Noël : un texte, des photos, une date facultative, ⭐ s'il est marquant. */
data class JournalEntry(
    val id: String,
    val editionId: String,
    val text: String,
    val date: LocalDate?,
    val starred: Boolean,
    val photoPaths: List<String>,
    val createdAt: Instant,
    val updatedAt: Instant,
)
