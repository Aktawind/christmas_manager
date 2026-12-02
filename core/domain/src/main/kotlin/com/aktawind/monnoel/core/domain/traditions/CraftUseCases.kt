package com.aktawind.monnoel.core.domain.traditions

import com.aktawind.monnoel.core.common.AppError
import com.aktawind.monnoel.core.common.AppResult
import com.aktawind.monnoel.core.common.IdGenerator
import com.aktawind.monnoel.core.common.TimeProvider
import com.aktawind.monnoel.core.domain.gifts.EditionGuard
import com.aktawind.monnoel.core.domain.repository.PhotoRepository
import com.aktawind.monnoel.core.domain.search.normalizeForSearch
import com.aktawind.monnoel.core.model.Craft
import com.aktawind.monnoel.core.model.CraftCategory
import com.aktawind.monnoel.core.model.CraftStatus
import com.aktawind.monnoel.core.model.CraftSupply
import com.aktawind.monnoel.core.model.CraftYear
import javax.inject.Inject

data class CraftDraft(
    val title: String,
    val category: CraftCategory = CraftCategory.DECORATION,
    val photoPath: String? = null,
    val tutorialUrl: String = "",
    val notes: String = "",
    val date: java.time.LocalDate? = null,
    val place: String = "",
    val dateYearly: Boolean = false,
)

/** Une idée de bricolage à piocher, avec ses fournitures de base. */
data class CraftIdea(val title: String, val category: CraftCategory, val supplies: List<String>)

val craftIdeas: List<CraftIdea> = listOf(
    CraftIdea(
        "Couronne de porte en branches de sapin",
        CraftCategory.DECORATION,
        listOf("Couronne en paille", "Branches de sapin", "Ruban", "Fil de fer"),
    ),
    CraftIdea(
        "Boules en pommes de pin pailletées",
        CraftCategory.DECORATION,
        listOf("Pommes de pin", "Peinture dorée", "Paillettes", "Ficelle"),
    ),
    CraftIdea("Guirlande d'oranges séchées", CraftCategory.DECORATION, listOf("Oranges", "Ficelle", "Bâtons de cannelle")),
    CraftIdea("Bougeoirs en bocaux givrés", CraftCategory.DECORATION, listOf("Bocaux", "Sel", "Colle", "Bougies chauffe-plat")),
    CraftIdea("Centre de table nature", CraftCategory.DECORATION, listOf("Rondin de bois", "Branches", "Bougies", "Pommes de pin")),
    CraftIdea("Flocons en papier découpé", CraftCategory.KIDS, listOf("Papier blanc", "Ciseaux")),
    CraftIdea("Bonhommes de neige en chaussettes", CraftCategory.KIDS, listOf("Chaussettes blanches", "Riz", "Boutons", "Ruban")),
    CraftIdea("Rennes en bouchons de liège", CraftCategory.KIDS, listOf("Bouchons", "Cure-pipes", "Yeux mobiles", "Pompons rouges")),
    CraftIdea("Étiquettes cadeaux faites main", CraftCategory.WRAPPING, listOf("Papier kraft", "Tampons", "Ficelle")),
    CraftIdea("Papier cadeau tamponné", CraftCategory.WRAPPING, listOf("Papier kraft", "Tampons", "Encre")),
    CraftIdea("Cartes de vœux brodées", CraftCategory.CARDS, listOf("Cartes blanches", "Fil à broder", "Aiguille")),
    CraftIdea("Cartes pop-up sapin", CraftCategory.CARDS, listOf("Papier cartonné", "Ciseaux", "Colle")),
    CraftIdea("Bougies parfumées à offrir", CraftCategory.HANDMADE_GIFT, listOf("Cire de soja", "Mèches", "Huile essentielle", "Pots")),
    CraftIdea(
        "Pots de mélange à cookies",
        CraftCategory.HANDMADE_GIFT,
        listOf("Bocaux", "Farine", "Sucre", "Pépites de chocolat", "Ruban"),
    ),
    CraftIdea("Sels de bain à la cannelle", CraftCategory.HANDMADE_GIFT, listOf("Gros sel", "Huile essentielle", "Petits pots")),
    CraftIdea(
        "Calendrier de l'Avent en rouleaux de papier",
        CraftCategory.DECORATION,
        listOf("Rouleaux de papier toilette", "Peinture", "Ficelle"),
    ),
    CraftIdea("Sapin en bois flotté", CraftCategory.DECORATION, listOf("Bois flotté", "Ficelle", "Petites boules")),
    CraftIdea("Étoile en bâtons de cannelle", CraftCategory.DECORATION, listOf("Bâtons de cannelle", "Ficelle", "Colle")),
    CraftIdea("Boules transparentes garnies", CraftCategory.DECORATION, listOf("Boules à remplir", "Mousse", "Mini-figurines")),
    CraftIdea("Guirlande de pop-corn", CraftCategory.DECORATION, listOf("Maïs à pop-corn", "Fil", "Aiguille")),
    CraftIdea("Chaussettes de Noël feutrine", CraftCategory.DECORATION, listOf("Feutrine rouge", "Feutrine blanche", "Fil", "Colle")),
    CraftIdea("Photophores en papier calque", CraftCategory.DECORATION, listOf("Papier calque", "Pots en verre", "Bougies chauffe-plat")),
    CraftIdea("Mobile de flocons", CraftCategory.DECORATION, listOf("Papier blanc", "Fil de pêche", "Branche")),
    CraftIdea("Couronne de l'Avent", CraftCategory.DECORATION, listOf("Couronne", "Branches de sapin", "4 bougies")),
    CraftIdea("Lanternes en pots de confiture", CraftCategory.DECORATION, listOf("Pots de confiture", "Fil de fer", "Peinture vitrail")),
    CraftIdea("Pommes d'amour de Noël", CraftCategory.HANDMADE_GIFT, listOf("Pommes", "Sucre", "Colorant rouge", "Bâtonnets")),
    CraftIdea("Sablés décorés en sachets", CraftCategory.HANDMADE_GIFT, listOf("Farine", "Beurre", "Sucre glace", "Sachets")),
    CraftIdea("Confiture de Noël", CraftCategory.HANDMADE_GIFT, listOf("Fruits", "Sucre", "Épices", "Pots")),
    CraftIdea("Savons faits maison", CraftCategory.HANDMADE_GIFT, listOf("Base de savon", "Moules", "Parfum")),
    CraftIdea("Marque-pages illustrés", CraftCategory.HANDMADE_GIFT, listOf("Papier épais", "Crayons", "Ruban")),
    CraftIdea("Paquets cadeaux en tissu (furoshiki)", CraftCategory.WRAPPING, listOf("Tissus", "Ruban")),
    CraftIdea("Sacs cadeaux en papier kraft", CraftCategory.WRAPPING, listOf("Papier kraft", "Colle", "Ficelle")),
    CraftIdea("Rubans et brins de sapin", CraftCategory.WRAPPING, listOf("Ruban", "Brins de sapin", "Étiquettes")),
    CraftIdea("Cartes en empreintes de doigts", CraftCategory.CARDS, listOf("Cartes", "Peinture", "Feutres")),
    CraftIdea("Cartes aquarelle", CraftCategory.CARDS, listOf("Papier aquarelle", "Aquarelle", "Enveloppes")),
    CraftIdea("Lettre au Père Noël décorée", CraftCategory.KIDS, listOf("Papier", "Gommettes", "Paillettes")),
    CraftIdea("Bonhommes en pâte à sel", CraftCategory.KIDS, listOf("Farine", "Sel", "Peinture")),
    CraftIdea("Sapin en assiette en carton", CraftCategory.KIDS, listOf("Assiettes en carton", "Peinture verte", "Gommettes")),
    CraftIdea("Lutins en rouleaux de carton", CraftCategory.KIDS, listOf("Rouleaux de carton", "Feutrine", "Yeux mobiles")),
    CraftIdea("Bonnets en laine pour la porte", CraftCategory.KIDS, listOf("Laine", "Rouleaux de carton")),
)

/** Idées pas encore dans les bricolages (même titre, accents et majuscules ignorés). */
fun availableCraftIdeas(existing: List<Craft>): List<CraftIdea> {
    val titles = existing.map { normalizeForSearch(it.title) }.toSet()
    return craftIdeas.filter { normalizeForSearch(it.title) !in titles }
}

class SaveCraftUseCase @Inject constructor(
    private val crafts: CraftRepository,
    private val photos: PhotoRepository,
    private val time: TimeProvider,
    private val ids: IdGenerator,
) {
    suspend operator fun invoke(id: String?, draft: CraftDraft): AppResult<Craft> {
        if (draft.title.isBlank()) return AppResult.Failure(AppError.InvalidInput)
        val existing = id?.let { crafts.getCraft(it) }
        existing?.photoPath?.takeIf { it != draft.photoPath }?.let { photos.deletePhoto(it) }
        val now = time.now()
        val craft = Craft(
            existing?.id ?: ids.newId(),
            draft.title.trim(),
            draft.photoPath,
            draft.category,
            draft.tutorialUrl.trim(),
            draft.notes.trim(),
            existing?.createdAt ?: now,
            now,
            date = draft.date,
            place = draft.place.trim(),
            dateYearly = draft.dateYearly && draft.date != null,
        )
        crafts.saveCraft(craft)
        return AppResult.Success(craft)
    }
}

class AddCraftIdeasUseCase @Inject constructor(
    private val save: SaveCraftUseCase,
    private val crafts: CraftRepository,
    private val ids: IdGenerator,
) {
    suspend operator fun invoke(ideas: List<CraftIdea>): Int = ideas.count { idea ->
        val craft = (save(null, CraftDraft(idea.title, idea.category)) as? AppResult.Success)?.value ?: return@count false
        idea.supplies.forEachIndexed { i, name -> crafts.saveSupply(CraftSupply(ids.newId(), craft.id, name, null, i)) }
        true
    }
}

class DeleteCraftUseCase @Inject constructor(private val crafts: CraftRepository, private val photos: PhotoRepository) {
    /** Archivé s'il a déjà été fait un Noël (le résultat reste dans le livre), sinon supprimé avec ses photos. */
    suspend operator fun invoke(id: String): AppResult<Unit> {
        val craft = crafts.getCraft(id) ?: return AppResult.Failure(AppError.NotFound)
        val years = crafts.getYearsOf(id)
        if (years.any { it.done }) {
            years.filterNot { it.done }.forEach { crafts.deleteYear(it.id) }
            crafts.saveCraft(craft.copy(archived = true))
        } else {
            crafts.deleteCraft(id)
            (listOfNotNull(craft.photoPath) + years.mapNotNull { it.resultPhotoPath }).forEach { photos.deletePhoto(it) }
        }
        return AppResult.Success(Unit)
    }
}

class SaveCraftSupplyUseCase @Inject constructor(private val crafts: CraftRepository, private val ids: IdGenerator) {
    suspend operator fun invoke(id: String?, craftId: String, name: String, priceCents: Long?): AppResult<CraftSupply> {
        if (name.isBlank() || (priceCents ?: 0) < 0) return AppResult.Failure(AppError.InvalidInput)
        val existing = crafts.getSupplies(craftId)
        val order = existing.firstOrNull { it.id == id }?.sortOrder ?: ((existing.maxOfOrNull { it.sortOrder } ?: -1) + 1)
        val supply = CraftSupply(id ?: ids.newId(), craftId, name.trim(), priceCents, order)
        crafts.saveSupply(supply)
        return AppResult.Success(supply)
    }
}

class DeleteCraftSupplyUseCase @Inject constructor(private val crafts: CraftRepository) {
    suspend operator fun invoke(id: String) = crafts.deleteSupply(id)
}

/**
 * Avancement d'un bricolage pour un Noël. null = simple idée (retiré du programme, photo du
 * résultat supprimée).
 */
class SetCraftStatusUseCase @Inject constructor(
    private val crafts: CraftRepository,
    private val photos: PhotoRepository,
    private val guard: EditionGuard,
    private val time: TimeProvider,
    private val ids: IdGenerator,
) {
    suspend operator fun invoke(editionId: String, craftId: String, status: CraftStatus?): AppResult<Unit> {
        guard.check(editionId)?.let { return AppResult.Failure(it) }
        val existing = crafts.getYear(editionId, craftId)
        when {
            status == null && existing != null -> {
                crafts.deleteYear(existing.id)
                existing.resultPhotoPath?.let { photos.deletePhoto(it) }
            }
            status != null -> crafts.saveYear(
                existing?.copy(status = status) ?: CraftYear(ids.newId(), editionId, craftId, status, null, time.now()),
            )
        }
        return AppResult.Success(Unit)
    }
}

/** Photo du résultat (le bricolage passe au programme s'il n'y était pas). */
class SetCraftResultPhotoUseCase @Inject constructor(
    private val crafts: CraftRepository,
    private val photos: PhotoRepository,
    private val guard: EditionGuard,
    private val time: TimeProvider,
    private val ids: IdGenerator,
) {
    suspend operator fun invoke(editionId: String, craftId: String, photoPath: String?): AppResult<Unit> {
        guard.check(editionId)?.let { return AppResult.Failure(it) }
        val existing = crafts.getYear(editionId, craftId)
        existing?.resultPhotoPath?.takeIf { it != photoPath }?.let { photos.deletePhoto(it) }
        val year = existing ?: CraftYear(ids.newId(), editionId, craftId, CraftStatus.DONE, null, time.now())
        crafts.saveYear(year.copy(resultPhotoPath = photoPath))
        return AppResult.Success(Unit)
    }
}

class SetCraftSupplyBoughtUseCase @Inject constructor(private val crafts: CraftRepository, private val guard: EditionGuard) {
    suspend operator fun invoke(editionId: String, supplyId: String, bought: Boolean): AppResult<Unit> {
        guard.check(editionId)?.let { return AppResult.Failure(it) }
        crafts.setBought(editionId, supplyId, bought)
        return AppResult.Success(Unit)
    }
}

/** Copie d'un bricolage avec ses fournitures (photo comprise), sans son avancement. */
class DuplicateCraftUseCase @Inject constructor(
    private val crafts: CraftRepository,
    private val photos: PhotoRepository,
    private val time: TimeProvider,
    private val ids: IdGenerator,
) {
    suspend operator fun invoke(id: String, newTitle: String): AppResult<Craft> {
        val source = crafts.getCraft(id) ?: return AppResult.Failure(AppError.NotFound)
        val now = time.now()
        val copy = source.copy(
            id = ids.newId(),
            title = newTitle.trim().ifBlank { source.title },
            photoPath = source.photoPath?.let { photos.copyPhoto(it) },
            createdAt = now,
            updatedAt = now,
        )
        crafts.saveCraft(copy)
        crafts.getSupplies(id).forEach { crafts.saveSupply(it.copy(id = ids.newId(), craftId = copy.id)) }
        return AppResult.Success(copy)
    }
}
