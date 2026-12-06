package com.program.rentingsystem

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.program.rentingsystem.databinding.ActivityEquipmentFormBinding

class EquipmentFormActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_MODE = "extra_mode"
        const val MODE_ADD = "add"
        const val MODE_EDIT = "edit"
        const val MODE_BOOK = "book"

        const val EXTRA_DEVICE_ID = "device_id"
        const val EXTRA_DEVICE_NAME = "device_name"
        const val EXTRA_DEVICE_CATEGORY = "device_category"
        const val EXTRA_DEVICE_DESCRIPTION = "device_description"
        const val EXTRA_DEVICE_OCCUPIED = "device_occupied"
    }

    private lateinit var binding: ActivityEquipmentFormBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityEquipmentFormBinding.inflate(layoutInflater)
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

        val mode = intent.getStringExtra(EXTRA_MODE) ?: MODE_ADD
        val deviceId = intent.getIntExtra(EXTRA_DEVICE_ID, -1)
        val initialName = intent.getStringExtra(EXTRA_DEVICE_NAME).orEmpty()
        val initialCategory = intent.getStringExtra(EXTRA_DEVICE_CATEGORY)
        val initialDescription = intent.getStringExtra(EXTRA_DEVICE_DESCRIPTION).orEmpty()
        val isOccupied = intent.getBooleanExtra(EXTRA_DEVICE_OCCUPIED, false)

        when (mode) {
            MODE_EDIT -> {
                binding.tvFormTitle.text = "Edit Equipment"
                binding.btnSaveEquipment.text = "Save Changes"
                binding.etDuration.visibility = View.GONE
                binding.btnReserve.visibility = View.GONE
            }
            MODE_BOOK -> {
                binding.tvFormTitle.text = "Book Equipment"
                binding.btnSaveEquipment.visibility = View.GONE
                binding.etDuration.requestFocus()
            }
            else -> {
                binding.tvFormTitle.text = "Add Equipment"
                binding.etDuration.visibility = View.GONE
                binding.btnReserve.visibility = View.GONE
            }
        }

        if (initialName.isNotEmpty()) {
            binding.etEquipmentName.setText(initialName)
        }
        if (initialDescription.isNotEmpty()) {
            binding.etDescription.setText(initialDescription)
        }
        if (initialCategory != null) {
            val categoriesArray = resources.getStringArray(R.array.SpinnerCategory)
            val categoryIndex = categoriesArray.indexOf(initialCategory)
            if (categoryIndex >= 0) {
                binding.SpinnerCategory.setSelection(categoryIndex)
            }
        }

        binding.btnSaveEquipment.setOnClickListener {
            val name = binding.etEquipmentName.text.toString().trim()
            if (name.isEmpty()) {
                binding.etEquipmentName.error = "Equipment name is required"
            } else {
                val resultIntent = Intent().apply {
                    putExtra(EXTRA_DEVICE_ID, deviceId)
                    putExtra(EXTRA_DEVICE_NAME, name)
                    putExtra(EXTRA_DEVICE_CATEGORY, binding.SpinnerCategory.selectedItem.toString())
                    putExtra(EXTRA_DEVICE_DESCRIPTION, binding.etDescription.text.toString().trim())
                }
                setResult(RESULT_OK, resultIntent)
                val message = if (mode == MODE_EDIT) "Equipment Updated" else "Equipment Saved"
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                finish()
            }
        }

        binding.btnReserve.setOnClickListener {
            if (isOccupied) {
                Toast.makeText(this, "This equipment is already occupied", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val name = binding.etEquipmentName.text.toString().trim()
            val days = binding.etDuration.text.toString().toIntOrNull()
            val descriptionExtra = binding.etDescription.text.toString().trim()

            if (name.isEmpty()) {
                binding.etEquipmentName.error = "Equipment name is required"
            } else if (days == null || days <= 0) {
                binding.etDuration.error = "Enter a valid rental duration"
            } else {
                Toast.makeText(this, "Reservation Confirmed", Toast.LENGTH_SHORT).show()
                val intent = Intent(this, ReservationDetailsActivity::class.java)
                intent.putExtra("name", name)
                intent.putExtra("category", binding.SpinnerCategory.selectedItem.toString())
                intent.putExtra("description", descriptionExtra)
                intent.putExtra("days", days)
                startActivity(intent)
                finish()
            }
        }
    }
}
