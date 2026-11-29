package com.aktawind.monnoel.feature.years.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.aktawind.monnoel.feature.years.YearsRoute
import com.aktawind.monnoel.feature.years.book.YearBookRoute
import kotlinx.serialization.Serializable

@Serializable
data object YearsDestination

/** Le livre d'un Noël ; [newMoment] ouvre directement « Raconter un moment ». */
@Serializable
data class YearBookDestination(val editionId: String, val newMoment: Boolean = false)

fun NavGraphBuilder.yearsScreen(navController: NavController, onYearSelected: () -> Unit, onSearch: () -> Unit) {
    composable<YearsDestination> {
        YearsRoute(
            onYearSelected = onYearSelected,
            onSearch = onSearch,
            onOpenBook = { navController.navigate(YearBookDestination(it)) },
        )
    }
    composable<YearBookDestination> { YearBookRoute(onBack = { navController.popBackStack() }) }
}
