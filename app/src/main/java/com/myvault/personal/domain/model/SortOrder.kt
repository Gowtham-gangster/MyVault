package com.myvault.personal.domain.model

enum class SortOrder(val label: String) {
    NEWEST("Newest first"),
    OLDEST("Oldest first"),
    NAME_ASC("Name (A to Z)"),
    NAME_DESC("Name (Z to A)"),
    LARGEST("Largest first"),
    SMALLEST("Smallest first")
}
