package com.program.rentingsystem

data class Device(
    val id: String = "",
    val name: String,
    val occupied: Boolean,
    val price: Double,
    val category: Categories,
    val description: String = ""
)
//BEFORE EACH CATEGORY HELD 2 VALUES NAME AND GOINGRATE NOW IT EACH CATEGORY HOLDS OBJECTS
enum class Categories(val equipment: Equipment) {
    ELECTRONICS(Electronics()),
    TOOLS(Tools()),
    SPORTS_EQUIPMENT(SportsEquipment());
//AFTER THE CHANGES WE WOULD HAVE TO WRITE device.category.equipment.dailyRate EVERYWHERE WHERE IT WAS PREVIOUSLY device.category.dailyRate
//    SO THIS IS JUST A SHORTCUT
    val displayName: String
        get() = equipment.displayName

    val dailyRate: Double
        get() = equipment.dailyRate
}
//MADE A ABSTRACT SUPERCLASS AND EACH OF THE CATEGORIES BELOW INHERIT FROM IT SO THEY ARE ALSO ABSTRACT
abstract class Equipment(
    val displayName: String,
    val dailyRate: Double
) {
    abstract fun calculatePayment(days: Int): Double
}

class Electronics : Equipment("Electronics", 15.0) {
    override fun calculatePayment(days: Int): Double {
        return dailyRate * days + 5.0
    }
}

class Tools : Equipment("Tools", 10.0) {
    override fun calculatePayment(days: Int): Double {
        val total = dailyRate * days
        return if (days >= 7) total * 0.9 else total
    }
}

class SportsEquipment : Equipment("Sports Equipment", 5.0) {
    override fun calculatePayment(days: Int): Double {
        return dailyRate * days
    }
}
