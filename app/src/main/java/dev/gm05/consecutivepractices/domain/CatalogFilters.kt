package dev.gm05.consecutivepractices.domain

data class CatalogFilters(
    val query: String = "",
    val type: String? = null,
    val generation: Int? = null,
) {
    val isActive: Boolean
        get() = query.isNotBlank() || type != null || generation != null
}
