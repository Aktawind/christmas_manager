package com.aktawind.monnoel.core.backup.format

import com.aktawind.monnoel.core.database.DefaultData
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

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
        // v12 -> v13 (v1.0.0) : traditions, inspirations et bricolages gérés de la même façon.
        13 to { json -> unifyProgram(json) },
        // v13 -> v14 (v1.0.0) : date et lieu portés par la tradition / l'inspiration / le bricolage.
        14 to { json -> moveDateAndPlace(json) },
        // v14 -> v15 (v1.1.0) : dates annuelles et couverture du livre, absentes des anciennes sauvegardes.
        15 to { json -> json },
    )

    fun upgrade(data: JsonObject, fromVersion: Int): JsonObject {
        var current = data
        for (version in fromVersion until BACKUP_FORMAT_VERSION) {
            val step = steps[version + 1] ?: error("Conversion manquante vers la version ${version + 1}")
            current = step(current)
        }
        return current
    }

    /** Chaque élément reprend la date et le lieu de son année la plus récente. */
    private fun moveDateAndPlace(json: JsonObject): JsonObject {
        fun JsonElement.str(key: String) = (this as? JsonObject)?.get(key)?.jsonPrimitive?.contentOrNull
        val yearOf = json["editions"]?.jsonArray.orEmpty().associate { it.str("id") to (it.str("year")?.toIntOrNull() ?: 0) }
        val result = json.toMutableMap()
        listOf(
            Triple("traditions", "traditionYears", "traditionId"),
            Triple("inspirations", "inspirationYears", "inspirationId"),
            Triple("crafts", "craftYears", "craftId"),
        ).forEach { (items, years, key) ->
            val byItem = json[years]?.jsonArray.orEmpty()
                .sortedByDescending { yearOf[it.str("editionId")] ?: 0 }
                .groupBy { it.str(key) }
            val list = json[items]?.jsonArray ?: return@forEach
            result[items] = JsonArray(
                list.map { element ->
                    val o = element.jsonObject.toMutableMap()
                    val rows = byItem[element.str("id")].orEmpty()
                    rows.firstNotNullOfOrNull { it.str("date") }?.let { o["date"] = JsonPrimitive(it) }
                    rows.firstNotNullOfOrNull { it.str("place")?.takeIf(String::isNotBlank) }?.let { o["place"] = JsonPrimitive(it) }
                    JsonObject(o)
                },
            )
        }
        return JsonObject(result)
    }

    /**
     * Dessins animés → films, activités supprimées, idées déco → inspirations « Décoration »,
     * « fait » et dates des inspirations → programme de chaque Noël, bricolages « En cours » → au programme.
     */
    private fun unifyProgram(json: JsonObject): JsonObject {
        fun JsonElement.str(key: String) = (this as? JsonObject)?.get(key)?.jsonPrimitive?.contentOrNull
        val removed = mutableSetOf<String>()
        val inspirations = json["inspirations"]?.jsonArray.orEmpty().mapNotNull { element ->
            val o = element.jsonObject
            when (o["kind"]?.jsonPrimitive?.contentOrNull) {
                "ACTIVITY" -> {
                    removed += o.str("id").orEmpty()
                    null
                }
                "CARTOON" -> JsonObject(o + ("kind" to JsonPrimitive("FILM")))
                else -> o
            }
        }
        val decor = json["decorIdeas"]?.jsonArray.orEmpty().map { element ->
            val o = element.jsonObject
            JsonObject(
                mapOf(
                    "id" to JsonPrimitive(o.str("id")),
                    "kind" to JsonPrimitive("DECORATION"),
                    "title" to JsonPrimitive(o.str("title")?.takeIf { it.isNotBlank() } ?: "Idée déco"),
                    "photoPath" to (o["photoPath"] ?: JsonNull),
                    "url" to JsonPrimitive(o.str("url").orEmpty()),
                    "notes" to JsonPrimitive(o.str("comment").orEmpty()),
                    "createdAt" to (o["createdAt"] ?: JsonPrimitive(0)),
                    "updatedAt" to (o["updatedAt"] ?: JsonPrimitive(0)),
                ),
            )
        }
        val years = linkedMapOf<Pair<String, String>, Pair<Boolean, String?>>()
        json["inspirationsDone"]?.jsonArray.orEmpty().forEach {
            val key = it.str("editionId").orEmpty() to it.str("inspirationId").orEmpty()
            years[key] = true to years[key]?.second
        }
        json["inspirationDates"]?.jsonArray.orEmpty().forEach {
            val key = it.str("editionId").orEmpty() to it.str("inspirationId").orEmpty()
            years[key] = (years[key]?.first ?: false) to it.str("date")
        }
        val inspirationYears = years.filterKeys { it.second !in removed }.map { (key, value) ->
            JsonObject(
                mapOf(
                    "id" to JsonPrimitive("${key.first}:${key.second}"),
                    "editionId" to JsonPrimitive(key.first),
                    "inspirationId" to JsonPrimitive(key.second),
                    "done" to JsonPrimitive(value.first),
                    "date" to (value.second?.let { JsonPrimitive(it) } ?: JsonNull),
                ),
            )
        }
        val craftYears = json["craftYears"]?.jsonArray.orEmpty().map { element ->
            val o = element.jsonObject
            if (o.str("status") == "IN_PROGRESS") JsonObject(o + ("status" to JsonPrimitive("PLANNED"))) else o
        }
        return JsonObject(
            json - setOf("inspirationsDone", "inspirationDates", "decorIdeas") + mapOf(
                "inspirations" to JsonArray(inspirations + decor),
                "inspirationYears" to JsonArray(inspirationYears),
                "craftYears" to JsonArray(craftYears),
            ),
        )
    }
}
