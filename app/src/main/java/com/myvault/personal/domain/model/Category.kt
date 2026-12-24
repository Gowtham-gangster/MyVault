package com.myvault.personal.domain.model

data class Category(
    val id: String,
    val name: String,
    val iconName: String,
    val isDefault: Boolean = false,
    val orderIndex: Int = 0,
    val documentCount: Int = 0
) {
    companion object {
        const val ID_IDENTITY = "cat_identity"
        const val ID_EDUCATION = "cat_education"
        const val ID_FINANCE = "cat_finance"
        const val ID_VEHICLE = "cat_vehicle"
        const val ID_PERSONAL = "cat_personal"
        const val ID_OTHER = "cat_other"

        // Legacy compatibility
        const val ID_WORK = "cat_work"

        val DEFAULT_CATEGORIES = listOf(
            Category(id = ID_IDENTITY, name = "Identity", iconName = "badge", isDefault = true, orderIndex = 0),
            Category(id = ID_EDUCATION, name = "Education", iconName = "school", isDefault = true, orderIndex = 1),
            Category(id = ID_FINANCE, name = "Banking & Finance", iconName = "account_balance", isDefault = true, orderIndex = 2),
            Category(id = ID_VEHICLE, name = "Vehicle", iconName = "directions_car", isDefault = true, orderIndex = 3),
            Category(id = ID_PERSONAL, name = "Personal", iconName = "person", isDefault = true, orderIndex = 4),
            Category(id = ID_OTHER, name = "Other", iconName = "folder", isDefault = true, orderIndex = 5)
        )
    }
}
