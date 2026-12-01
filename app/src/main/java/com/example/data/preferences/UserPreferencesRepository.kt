package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "spendpulse_user_prefs"
)

data class UserPreferences(
    val weeklyBudgetTarget: Double = 350.0,
    val currencySymbol: String = "$",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val quickAmounts: List<Double> = listOf(5.0, 12.0, 25.0, 50.0, 100.0),
    val paymentMethods: List<String> = listOf("Card", "Cash", "Mobile Pay", "Transfer")
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val WEEKLY_BUDGET = doublePreferencesKey("weekly_budget_target")
        val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val QUICK_AMOUNTS = stringPreferencesKey("quick_amounts_csv")
        val PAYMENT_METHODS = stringPreferencesKey("payment_methods_pipe")
    }

    val preferencesFlow: Flow<UserPreferences> = context.userPreferencesDataStore.data.map { prefs ->
        val budget = prefs[Keys.WEEKLY_BUDGET] ?: 350.0
        val currency = prefs[Keys.CURRENCY_SYMBOL] ?: "$"
        val theme = prefs[Keys.THEME_MODE]?.let { name ->
            runCatching { ThemeMode.valueOf(name) }.getOrDefault(ThemeMode.SYSTEM)
        } ?: ThemeMode.SYSTEM
        val quickAmounts = prefs[Keys.QUICK_AMOUNTS]
            ?.split(",")
            ?.mapNotNull { it.trim().toDoubleOrNull() }
            ?.filter { it > 0.0 }
            ?.takeIf { it.isNotEmpty() }
            ?: listOf(5.0, 12.0, 25.0, 50.0, 100.0)
        val paymentMethods = prefs[Keys.PAYMENT_METHODS]
            ?.split("|")
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?.takeIf { it.isNotEmpty() }
            ?: listOf("Card", "Cash", "Mobile Pay", "Transfer")

        UserPreferences(
            weeklyBudgetTarget = budget,
            currencySymbol = currency,
            themeMode = theme,
            quickAmounts = quickAmounts,
            paymentMethods = paymentMethods
        )
    }

    suspend fun setWeeklyBudget(amount: Double) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.WEEKLY_BUDGET] = amount.coerceAtLeast(1.0)
        }
    }

    suspend fun setCurrencySymbol(symbol: String) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.CURRENCY_SYMBOL] = symbol.trim().ifBlank { "$" }
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setQuickAmounts(amounts: List<Double>) {
        val sanitized = amounts.filter { it > 0.0 }.distinct().sorted()
        if (sanitized.isEmpty()) return
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.QUICK_AMOUNTS] = sanitized.joinToString(",")
        }
    }

    suspend fun setPaymentMethods(methods: List<String>) {
        val sanitized = methods.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (sanitized.isEmpty()) return
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.PAYMENT_METHODS] = sanitized.joinToString("|")
        }
    }
}
