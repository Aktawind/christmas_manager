package com.aktawind.monnoel.core.backup.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.aktawind.monnoel.core.backup.format.AdventBoxDto
import com.aktawind.monnoel.core.backup.format.AdventCalendarDto
import com.aktawind.monnoel.core.backup.format.AdventCalendarPersonDto
import com.aktawind.monnoel.core.backup.format.AdventSupplyDto
import com.aktawind.monnoel.core.backup.format.AdventTemplateBoxDto
import com.aktawind.monnoel.core.backup.format.AdventTemplateDto
import com.aktawind.monnoel.core.backup.format.BackupArchive
import com.aktawind.monnoel.core.backup.format.BackupData
import com.aktawind.monnoel.core.backup.format.CraftDto
import com.aktawind.monnoel.core.backup.format.CraftSupplyBoughtDto
import com.aktawind.monnoel.core.backup.format.CraftSupplyDto
import com.aktawind.monnoel.core.backup.format.CraftYearDto
import com.aktawind.monnoel.core.backup.format.DismissedSuggestionDto
import com.aktawind.monnoel.core.backup.format.EditionDto
import com.aktawind.monnoel.core.backup.format.ExpenseDto
import com.aktawind.monnoel.core.backup.format.GiftCategoryDto
import com.aktawind.monnoel.core.backup.format.GiftIdeaDto
import com.aktawind.monnoel.core.backup.format.IdeaPersonDto
import com.aktawind.monnoel.core.backup.format.IdeaRequestDto
import com.aktawind.monnoel.core.backup.format.InspirationDto
import com.aktawind.monnoel.core.backup.format.InspirationYearDto
import com.aktawind.monnoel.core.backup.format.JournalEntryDto
import com.aktawind.monnoel.core.backup.format.JournalPhotoDto
import com.aktawind.monnoel.core.backup.format.MealDishDto
import com.aktawind.monnoel.core.backup.format.MealDto
import com.aktawind.monnoel.core.backup.format.MealPersonDto
import com.aktawind.monnoel.core.backup.format.PersonBudgetDto
import com.aktawind.monnoel.core.backup.format.PersonDto
import com.aktawind.monnoel.core.backup.format.PersonGiftsDoneDto
import com.aktawind.monnoel.core.backup.format.PlannedGiftDto
import com.aktawind.monnoel.core.backup.format.ProductionDto
import com.aktawind.monnoel.core.backup.format.RecipeCategoryDto
import com.aktawind.monnoel.core.backup.format.RecipeDto
import com.aktawind.monnoel.core.backup.format.SpecialDateDto
import com.aktawind.monnoel.core.backup.format.TaskDto
import com.aktawind.monnoel.core.backup.format.TraditionDto
import com.aktawind.monnoel.core.backup.format.TraditionPersonDto
import com.aktawind.monnoel.core.backup.format.TraditionYearDto
import com.aktawind.monnoel.core.backup.format.WhisperDto
import com.aktawind.monnoel.core.database.MonNoelDatabase
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupDataSourceTest {
    private lateinit var db: MonNoelDatabase
    private lateinit var source: BackupDataSource

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, MonNoelDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        source = BackupDataSource(db)
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `export puis import restaure exactement les donnees`() = runTest {
        val data = BackupData(
            editions = listOf(
                EditionDto("a", 2025, "ARCHIVED", null, 1L, 2L),
                EditionDto("b", 2026, "ACTIVE", 30_000, 3L, 4L),
            ),
        )
        source.replaceAll(data)
        val out = ByteArrayOutputStream()
        BackupArchive.write(out, source.snapshot(), null, "0.1.0", 1, Instant.EPOCH)

        source.replaceAll(BackupData())
        assertEquals(0, source.snapshot().editions.size)

        source.replaceAll(BackupArchive.read(ByteArrayInputStream(out.toByteArray()), null).data)
        assertEquals(data.editions.sortedBy { it.year }, source.snapshot().editions.sortedBy { it.year })
    }

    @Test
    fun `aller-retour complet avec personnes, idees, cadeaux et enveloppes`() = runTest {
        val data = BackupData(
            editions = listOf(EditionDto("e", 2026, "ACTIVE", null, 1L, 1L)),
            giftCategories = listOf(GiftCategoryDto("c", "Livres", 0)),
            persons = listOf(PersonDto("p", "Léa", "Martin", "photos/p.jpg", "lecture", "", 1L, 1L)),
            giftIdeas = listOf(GiftIdeaDto("i", "Roman", "", null, 1_500, "https://x", "Librairie", "", "c", 1L, 1L)),
            ideaPersons = listOf(IdeaPersonDto("i", "p")),
            plannedGifts = listOf(
                PlannedGiftDto(
                    "g", "e", "p", "Léa Martin", "i", "Roman", "", "photos/g.jpg", 1_500, 20_400L, "Librairie",
                    "https://x", "SUIVI", "", "c", "ORDERED", 1L, 2L,
                ),
            ),
            personBudgets = listOf(PersonBudgetDto("e", "p", 5_000)),
            adventCalendars = listOf(AdventCalendarDto("c", "e", "Lucas", "", null, "Lutin", 3_000, "", 24, 1L, 1L)),
            adventCalendarPersons = listOf(AdventCalendarPersonDto("c", "p")),
            adventSupplies = listOf(AdventSupplyDto("s", "c", "Sachets", 24, 500, true, 0)),
            adventBoxes = listOf(
                AdventBoxDto("b1", "c", 1, "TREAT", "Chocolat", null, 150, "", "", "READY", "", "s"),
                AdventBoxDto("b2", "c", 2, null, "", null, null, "", "", "TO_FIND", "", null),
            ),
            tasks = listOf(TaskDto("t", "e", "Emballer", "", "TODO", "GIFTS", "", "GIFT", "g", "GIFT_WRAP:g", 1L, 1L)),
            recipeCategories = listOf(RecipeCategoryDto("rc", "Bûches", 0)),
            recipes = listOf(RecipeDto("r", "Bûche", "photos/r.jpg", "rc", "", 1L, 1L)),
            productions = listOf(ProductionDto("pr", "e", "r", "Bûche", "photos/rp.jpg", 2, "Réveillon", "TO_DO", null, "", 1L, 1L)),
            meals = listOf(
                MealDto(
                    "m", "e", "Réveillon", "CHRISTMAS_EVE", "2026-12-24", "Chez nous", "Oncle Paul\nTata Jo", 12_000, "", 1L, 1L,
                    "STARTER,DESSERT",
                ),
            ),
            mealPersons = listOf(MealPersonDto("m", "p")),
            traditions = listOf(
                TraditionDto("tr", "Lutin farceur", null, "HOME", "ADVENT", "", true, 1L, 1L),
                TraditionDto("old", "Ancienne", null, "HOME", "ADVENT", "", false, 1L, 1L, archived = true),
            ),
            traditionPersons = listOf(TraditionPersonDto("tr", "p")),
            traditionYears = listOf(TraditionYearDto("ty", "e", "tr", true, "photos/ty.jpg", "Magique", 1L, "2026-12-06")),
            inspirations = listOf(InspirationDto("in", "FILM", "Le Pôle Express", null, "", "", 1L, 1L)),
            inspirationYears = listOf(InspirationYearDto("iy", "e", "in", true, "photos/iy.jpg", "Génial", "2026-12-20", 1L)),
            personsGiftsDone = listOf(PersonGiftsDoneDto("e", "p")),
            journalEntries = listOf(JournalEntryDto("j", "e", "Tom a mis l'étoile", "2026-12-06", true, 1L, 1L)),
            journalPhotos = listOf(JournalPhotoDto("j-0", "j", "photos/j.jpg", 0)),
            specialDates = listOf(SpecialDateDto("sd", 12, 13, "Sainte-Lucie", "🕯️")),
            crafts = listOf(CraftDto("cr", "Couronne", "photos/cr.jpg", "DECORATION", "https://tuto", "", 1L, 1L)),
            craftSupplies = listOf(CraftSupplyDto("cs", "cr", "Ruban", 450, 0), CraftSupplyDto("cs2", "cr", "Colle", null, 1)),
            craftYears = listOf(CraftYearDto("cy", "e", "cr", "DONE", "photos/cy.jpg", 1L, "Réussi", "2026-12-12")),
            craftSuppliesBought = listOf(CraftSupplyBoughtDto("e", "cs")),
            ideaRequests = listOf(IdeaRequestDto("r", "e", "TO_SEND", "p", null, "Collègues", "t", 1L)),
            whispers = listOf(WhisperDto("w", "e", "p", "Montre", 8_000, "", "p", "Léa Martin", false, "", 1L, 1L, "photos/w.jpg")),
            expenses = listOf(ExpenseDto("x", "e", "Sapin", 4_500, "TREE", true, "", 1L, 1L)),
            mealDishes = listOf(MealDishDto("d", "m", "DESSERT", "r", "Bûche", "photos/rd.jpg", "Mamie", true, false, 0, 1L, 2_400)),
            dismissedSuggestions = listOf(DismissedSuggestionDto("e", "SUPPLY_BUY:s")),
            adventTemplates = listOf(AdventTemplateDto("t", "Modèle lutin", "Lutin", "", 24, 1L)),
            adventTemplateBoxes = listOf(AdventTemplateBoxDto("tb", "t", 3, "GAME", "Énigme", null, "", "", "")),
        )
        source.replaceAll(data)
        val out = ByteArrayOutputStream()
        BackupArchive.write(out, source.snapshot(), null, "0.2.0", 1, Instant.EPOCH)
        source.replaceAll(BackupData())
        source.replaceAll(BackupArchive.read(ByteArrayInputStream(out.toByteArray()), null).data)
        assertEquals(data, source.snapshot())
    }

    @Test
    fun `un import invalide ne modifie rien`() = runTest {
        val original = BackupData(editions = listOf(EditionDto("a", 2025, "ACTIVE", null, 1L, 1L)))
        source.replaceAll(original)
        // Deux années identiques : violation de contrainte unique, la transaction est annulée.
        val invalid = BackupData(
            editions = listOf(
                EditionDto("x", 2030, "ACTIVE", null, 1L, 1L),
                EditionDto("y", 2030, "ACTIVE", null, 1L, 1L),
            ),
        )
        assertFailsWith<Exception> { source.replaceAll(invalid) }
        assertEquals(original.editions, source.snapshot().editions)
    }
}
