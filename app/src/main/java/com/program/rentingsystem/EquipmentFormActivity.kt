package com.program.rentingsystem

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.content.Intent

class EquipmentFormActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_equipment_form)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        val equipmentName = findViewById<EditText>(/* id = */ R.id.etEquipmentName)
        val category = findViewById<Spinner>(R.id.SpinnerCategory)
        val description = findViewById<EditText>(R.id.etDescription)
        val duration = findViewById<EditText>(R.id.etDuration)
        val saveButton = findViewById<Button>(R.id.btnSaveEquipment)
        val reserveButton = findViewById<Button>(R.id.btnReserve)

//        CHECKS FOR NAME
        saveButton.setOnClickListener {
            val name = equipmentName.text.toString().trim()
            if(name.isEmpty()){
                equipmentName.error = "Equipment name is required"
            }
            else
            {
                Toast.makeText(this,"Equipment Saved",Toast.LENGTH_SHORT).show()
            }
        }
//        CHEKCS FOR NAME AND IF NUMBER OF DAYS IS VALID
        reserveButton.setOnClickListener {
            val name = equipmentName.text.toString().trim()
            val days = duration.text.toString().toIntOrNull()
            val descriptionextra = description.text.toString().trim()
            if(name.isEmpty()){
                equipmentName.error = "Equipment name is required"
            }
            else if((days == null) || (days <= 0))
            {
                duration.error = "Enter a valid rental duration"
            }
            else{
                Toast.makeText(this,"Reservation Confirmed",Toast.LENGTH_SHORT).show()
//                CHANGES SCREEN
                val intent = Intent(this,ReservationDetailsActivity::class.java)
//                THE STUFF THAT GETS TRANSFERED FROM SCREEN 2 TO SCREEN 3
                intent.putExtra("name",name)
                intent.putExtra("category",category.selectedItem.toString())
                intent.putExtra("description",descriptionextra)
                intent.putExtra("days",days)
                startActivity(intent)
            }
        }

    }
}