package com.program.rentingsystem

data class Device(
    val id: String = "",
    val name: String,
    val occupied: Boolean,
    val price: Double,
    val category: Categories,
    val description: String = ""
)

enum class Categories(val displayName: String, val dailyRate: Double) {
    ELECTRONICS("Electronics", 15.0),
    TOOLS("Tools", 10.0),
    SPORTS_EQUIPMENT("Sports Equipment", 5.0)
}
