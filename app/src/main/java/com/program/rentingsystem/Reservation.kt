package com.program.rentingsystem

data class Reservation(
    val id: String = "",
    val deviceId: String = "",
    val deviceName: String = "",
    val category: Categories = Categories.ELECTRONICS,
    val description: String = "",
    val days: Int = 0,
    val totalPayment: Double = 0.0,
    val status: String = "Reserved"
)
