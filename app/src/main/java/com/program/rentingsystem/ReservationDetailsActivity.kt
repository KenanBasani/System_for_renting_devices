package com.program.rentingsystem

import android.annotation.SuppressLint
import android.os.Bundle
import android.widget.Button
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.widget.TextView
import android.widget.Toast


class ReservationDetailsActivity : AppCompatActivity() {
    @SuppressLint("SetTextI18n")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_reservation_details)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
//        THESE 4 GET THE VALUES THAT ARE TRANSFERING FROM SCREEN 2 TO SCREEN 3
        val name = intent.getStringExtra("name")
        val category = intent.getStringExtra("category")
        val description = intent.getStringExtra("description")
        val days = intent.getIntExtra("days",0)


        val tvName = findViewById<TextView>(R.id.tvEquipmentName)
        val tvCategory = findViewById<TextView>(R.id.tvCategory)
        val tvDescription = findViewById<TextView>(R.id.tvDescription)
        val tvDuration = findViewById<TextView>(R.id.tvDuration)
        val tvStatus = findViewById<TextView>(R.id.tvStatus)
        val tvPayment = findViewById<TextView>(R.id.tvPayment)

        tvName.text = name
        tvCategory.text = "Category: $category"
        tvDescription.text = "Description: $description"
        tvDuration.text = "Rental Duration: $days days"

        val dailyRate = when (category){
            "Electronics"->15
            "Tools"->10
            "Sports Equipment"->5
            else -> 0
        }
        val totalExpense = dailyRate*days
        tvPayment.text = "Total Expense:$totalExpense€"

        val returnButton = findViewById<Button>(R.id.btnReturnEquipment)
        val cancelButton = findViewById<Button>(R.id.btnCancelReservation)
        val backButton = findViewById<Button>(R.id.btnGoBack)

//        RETURN BUTTON
        returnButton.setOnClickListener {
            tvStatus.text = "Status: Returned"
            returnButton.isEnabled = false
            cancelButton.isEnabled = false
            Toast.makeText(this,"Equipment returned successfully",Toast.LENGTH_SHORT).show()
        }
//        CANCEL BUTTON IT'S THE SAME AS THE RETURN ONE
        cancelButton.setOnClickListener {
            tvStatus.text = "Status: Cancelled"
            returnButton.isEnabled = false
            cancelButton.isEnabled = false
            tvPayment.text = "Total Expense: 0€"
            Toast.makeText(this, "Reservation cancelled", Toast.LENGTH_SHORT).show()
        }
//        CLOSES SCREEN 3 RETURNS TO SCREEN 2
        backButton.setOnClickListener {
            finish()
        }
    }
}