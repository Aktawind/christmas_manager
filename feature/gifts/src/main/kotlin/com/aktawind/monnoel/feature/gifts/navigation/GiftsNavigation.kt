package com.aktawind.monnoel.feature.gifts.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.aktawind.monnoel.feature.gifts.GiftsRoute
import com.aktawind.monnoel.feature.gifts.edit.GiftEditRoute
import com.aktawind.monnoel.feature.gifts.person.PersonEditRoute
import com.aktawind.monnoel.feature.gifts.person.PersonRoute
import kotlinx.serialization.Serializable

@Serializable
data class GiftsDestination(val tab: String? = null)

/**
 * L'écran unique d'un cadeau, d'une idée ou d'une idée soufflée : l'élément ouvert ([giftId],
 * [ideaId] ou [whisperId]), ou un nouvel élément de sorte [kind] (GIFT, IDEA, WHISPER) pour [personId].
 */
@Serializable
data class GiftEditDestination(
    val giftId: String? = null,
    val personId: String? = null,
    val ideaId: String? = null,
    val whisperId: String? = null,
    val kind: String? = null,
)

@Serializable
data class PersonDestination(val personId: String)

@Serializable
data class PersonEditDestination(val personId: String? = null)

fun NavGraphBuilder.giftsGraph(navController: NavController) {
    composable<GiftsDestination> { entry ->
        GiftsRoute(
            onOpenGift = { navController.navigate(GiftEditDestination(giftId = it)) },
            onNewGift = { navController.navigate(GiftEditDestination()) },
            onOpenPerson = { navController.navigate(PersonDestination(it)) },
            onNewPerson = { navController.navigate(PersonEditDestination()) },
            onOpenIdea = { navController.navigate(GiftEditDestination(ideaId = it)) },
            requestedTab = entry.toRoute<GiftsDestination>().tab,
        )
    }
    composable<GiftEditDestination> {
        GiftEditRoute(
            onDone = { navController.popBackStack() },
            onOpenCopy = { copy -> navController.navigate(copy) { popUpTo<GiftEditDestination> { inclusive = true } } },
        )
    }
    composable<PersonDestination> {
        PersonRoute(
            onBack = { navController.popBackStack() },
            onEdit = { navController.navigate(PersonEditDestination(it)) },
            onOpenGift = { navController.navigate(GiftEditDestination(giftId = it)) },
            onNewGift = { navController.navigate(GiftEditDestination(personId = it)) },
            onOpenIdea = { navController.navigate(GiftEditDestination(ideaId = it)) },
            onNewIdea = { navController.navigate(GiftEditDestination(personId = it, kind = "IDEA")) },
            onOpenWhisper = { navController.navigate(GiftEditDestination(whisperId = it)) },
            onNewWhisper = { navController.navigate(GiftEditDestination(personId = it, kind = "WHISPER")) },
            onNewReceived = { navController.navigate(GiftEditDestination(personId = it, kind = "RECEIVED")) },
        )
    }
    composable<PersonEditDestination> {
        PersonEditRoute(
            onSaved = { id, isNew ->
                navController.popBackStack()
                if (isNew) navController.navigate(PersonDestination(id))
            },
            onDeleted = { navController.popBackStack<GiftsDestination>(inclusive = false) },
            onCancel = { navController.popBackStack() },
        )
    }
}
