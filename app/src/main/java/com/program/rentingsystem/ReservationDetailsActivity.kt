package com.program.rentingsystem

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.program.rentingsystem.databinding.ActivityReservationDetailsBinding

class ReservationDetailsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReservationDetailsBinding

    @SuppressLint("SetTextI18n")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityReservationDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val initialLeft = binding.main.paddingLeft
        val initialTop = binding.main.paddingTop
        val initialRight = binding.main.paddingRight
        val initialBottom = binding.main.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                initialLeft + systemBars.left,
                initialTop + systemBars.top,
                initialRight + systemBars.right,
                initialBottom + systemBars.bottom
            )
            insets
        }

        val name = intent.getStringExtra("name")
        val category = intent.getStringExtra("category")
        val description = intent.getStringExtra("description")
        val days = intent.getIntExtra("days", 0)

        binding.tvEquipmentName.text = name
        binding.tvCategory.text = "Category: $category"
        binding.tvDescription.text = "Description: $description"
        binding.tvDuration.text = "Rental Duration: $days days"

        val dailyRate = when (category) {
            "Electronics" -> 15
            "Tools" -> 10
            "Sports Equipment" -> 5
            else -> 0
        }
        val totalExpense = dailyRate * days
        binding.tvPayment.text = "Total Expense:$totalExpense€"

        binding.btnReturnEquipment.setOnClickListener {
            binding.tvStatus.text = "Status: Returned"
            binding.btnReturnEquipment.isEnabled = false
            binding.btnCancelReservation.isEnabled = false
            Toast.makeText(this, "Equipment returned successfully", Toast.LENGTH_SHORT).show()
        }

        binding.btnCancelReservation.setOnClickListener {
            binding.tvStatus.text = "Status: Cancelled"
            binding.btnReturnEquipment.isEnabled = false
            binding.btnCancelReservation.isEnabled = false
            binding.tvPayment.text = "Total Expense: 0€"
            Toast.makeText(this, "Reservation cancelled", Toast.LENGTH_SHORT).show()
        }

        binding.btnGoBack.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(intent)
            finish()
        }
    }
}
