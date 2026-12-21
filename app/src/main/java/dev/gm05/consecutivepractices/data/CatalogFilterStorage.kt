package dev.gm05.consecutivepractices.data

import android.content.SharedPreferences
import androidx.core.content.edit
import dev.gm05.consecutivepractices.domain.CatalogFilters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class CatalogFilterStorage(private val preferences: SharedPreferences) {
    fun read() = CatalogFilters(
        query = preferences.getString("query", "").orEmpty(),
        type = preferences.getString("type", null),
        generation = preferences.getInt("generation", 0).takeIf { it > 0 },
    )

    fun save(filters: CatalogFilters) {
        preferences.edit {
            putString("query", filters.query)
            putString("type", filters.type)
            putInt("generation", filters.generation ?: 0)
        }
    }
}

internal class CatalogFilterCache(initialFilters: CatalogFilters) {
    private val _filters = MutableStateFlow(initialFilters)
    val filters = _filters.asStateFlow()

    fun update(filters: CatalogFilters) {
        _filters.value = filters
    }
}
