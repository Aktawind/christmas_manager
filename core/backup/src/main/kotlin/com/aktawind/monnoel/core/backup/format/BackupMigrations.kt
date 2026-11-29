package com.aktawind.monnoel.core.backup.format

import com.aktawind.monnoel.core.database.DefaultData
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Conversion des anciennes versions de `data.json` vers la version courante.
 * Exemple futur : `2 -> { json -> ajouter le champ … }`.
 */
internal object BackupMigrations {
    private val steps: Map<Int, (JsonObject) -> JsonObject> = mapOf(
        // v1 (v0.1.0) -> v2 (v0.2.0) : apparition des catégories de cadeaux, créées par défaut.
        2 to { json ->
            val categories = DefaultData.giftCategories.mapIndexed { index, (id, name) ->
                JsonObject(
                    mapOf(
                        "id" to JsonPrimitive(id),
                        "name" to JsonPrimitive(name),
                        "sortOrder" to JsonPrimitive(index),
                    ),
                )
            }
            JsonObject(json + ("giftCategories" to JsonArray(categories)))
        },
        // v2 (v0.2.0) -> v3 (v0.3.0) : calendriers de l'Avent, absents des anciennes sauvegardes.
        3 to { json -> json },
        // v3 -> v4 (v0.3.0) : fournitures enrichies (photo, type, contenu, fournisseur), valeurs par défaut.
        4 to { json -> json },
        // v4 -> v5 (v0.4.0) : ma liste de lutin, absente des anciennes sauvegardes.
        5 to { json -> json },
        // v5 -> v6 (v0.5.0) : cuisine ; les catégories de recettes par défaut sont ajoutées.
        6 to { json ->
            val categories = DefaultData.recipeCategories.mapIndexed { index, (id, name) ->
                JsonObject(mapOf("id" to JsonPrimitive(id), "name" to JsonPrimitive(name), "sortOrder" to JsonPrimitive(index)))
            }
            JsonObject(json + ("recipeCategories" to JsonArray(categories)))
        },
        // v6 -> v7 (v0.6.0) : repas, absents des anciennes sauvegardes.
        7 to { json -> json },
        // v7 -> v8 (v0.7.0) : autres dépenses, absentes des anciennes sauvegardes.
        8 to { json -> json },
        // v8 -> v9 (v0.7.0) : idées soufflées et demandes d'idées, absentes des anciennes sauvegardes.
        9 to { json -> json },
        // v9 -> v10 (v0.8.0) : traditions, inspirations et dates qui comptent, absentes des anciennes sauvegardes.
        10 to { json -> json },
        // v10 -> v11 (v0.9.0) : bricolages et décoration, absents des anciennes sauvegardes.
        11 to { json -> json },
        // v11 -> v12 (v0.10.0) : journal de Noël, absent des anciennes sauvegardes.
        12 to { json -> json },
    )

    fun upgrade(data: JsonObject, fromVersion: Int): JsonObject {
        var current = data
        for (version in fromVersion until BACKUP_FORMAT_VERSION) {
            val step = steps[version + 1] ?: error("Conversion manquante vers la version ${version + 1}")
            current = step(current)
        }
        return current
    }
}
