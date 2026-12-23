package io.github.sajeyks.greencost.feature.transactions.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import io.github.sajeyks.greencost.feature.transactions.TransactionsScreen
import kotlinx.serialization.Serializable
import java.time.YearMonth

/** [month] as "2026-03" to open on one month; null for everything. */
@Serializable data class TransactionsRoute(val month: String? = null)

fun NavController.navigateToTransactions(month: YearMonth? = null) = navigate(TransactionsRoute(month?.toString()))

fun NavGraphBuilder.transactionsScreen(onBack: () -> Unit) {
    composable<TransactionsRoute> { TransactionsScreen(onBack = onBack) }
}
