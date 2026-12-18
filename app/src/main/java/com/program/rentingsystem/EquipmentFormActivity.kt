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

    private lateinit var binding: ActivityEquipmentFormBinding

    // same FirebaseManager setup as Screen 1 (MainActivity)
    // currentDevice stays null in "add" mode, and gets filled by getDeviceById() in "edit" or "book" mode
    private val firebaseManager = FirebaseManager()
    private var currentDevice: Device? = null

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

        // Screen 1 only passed us "mode" and "deviceId" (see openEquipmentForm in MainActivity)
        val mode = intent.getStringExtra("mode") ?: "add"
        val deviceId = intent.getStringExtra("deviceId").orEmpty()

        // this one screen handles all 3 modes (add, edit, book) by just hiding whatever buttons/fields arent needed
        when (mode) {
            "edit" -> {
                binding.tvFormTitle.text = "Edit Equipment"
                binding.btnSaveEquipment.text = "Save Changes"
                binding.etDuration.visibility = View.GONE
                binding.btnReserve.visibility = View.GONE
                binding.btnDeleteEquipment.visibility = View.VISIBLE
            }
            "book" -> {
                binding.tvFormTitle.text = "Book Equipment"
                binding.btnSaveEquipment.visibility = View.GONE
                binding.btnDeleteEquipment.visibility = View.GONE
                // lock name & category in book mode so u dont accidentally change what device u are renting
                binding.etEquipmentName.isEnabled = false
                binding.SpinnerCategory.isEnabled = false
                binding.etDuration.requestFocus()
            }
            else -> {
                binding.tvFormTitle.text = "Add Equipment"
                binding.etDuration.visibility = View.GONE
                binding.btnReserve.visibility = View.GONE
                binding.btnDeleteEquipment.visibility = View.GONE
            }
        }

        // if we got a deviceId (edit or book mode), pull the real doc from firestore and pre-fill the form
        if (deviceId.isNotBlank()) {
            firebaseManager.getDeviceById(
                deviceId = deviceId,
                onSuccess = { device ->
                    if (device == null) {
                        Toast.makeText(this, "Device not found", Toast.LENGTH_SHORT).show()
                        finish()
                        return@getDeviceById
                    }
                    currentDevice = device
                    binding.etEquipmentName.setText(device.name)
                    binding.etDescription.setText(device.description)

                    // find which index in SpinnerCategory matches the device's category so the dropdown shows the right one
                    val categoriesArray = resources.getStringArray(R.array.SpinnerCategory)
                    val categoryIndex = categoriesArray.indexOf(device.category.displayName)
                    if (categoryIndex >= 0) {
                        binding.SpinnerCategory.setSelection(categoryIndex)
                    }
                },
                onError = { msg ->
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                }
            )
        }

        // handles both Add and Edit: validates name, picks category + daily rate, writes to firestore,
        // and calls finish() so MainActivity.onResume() reloads the updated list
        binding.btnSaveEquipment.setOnClickListener {
            val name = binding.etEquipmentName.text.toString().trim()
            val description = binding.etDescription.text.toString().trim()
            if (name.isEmpty()) {
                binding.etEquipmentName.error = "Equipment name is required"
                return@setOnClickListener
            }

            val category = categoryFromSpinner(binding.SpinnerCategory.selectedItem.toString())
            binding.btnSaveEquipment.isEnabled = false

            if (mode == "edit") {
                val existing = currentDevice
                if (existing == null) {
                    binding.btnSaveEquipment.isEnabled = true
                    Toast.makeText(this, "Device is still loading", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                // keep the same id and occupied status, only update the edited fields
                val updatedDevice = existing.copy(
                    name = name,
                    price = category.dailyRate,
                    category = category,
                    description = description
                )
                firebaseManager.updateDevice(
                    device = updatedDevice,
                    onSuccess = {
                        Toast.makeText(this, "Equipment Updated", Toast.LENGTH_SHORT).show()
                        finish()
                    },
                    onError = { msg ->
                        binding.btnSaveEquipment.isEnabled = true
                        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                    }
                )
            } else {
                val newDevice = Device(
                    name = name,
                    occupied = false,
                    price = category.dailyRate,
                    category = category,
                    description = description
                )
                firebaseManager.addDevice(
                    device = newDevice,
                    onSuccess = {
                        Toast.makeText(this, "Equipment Saved", Toast.LENGTH_SHORT).show()
                        finish()
                    },
                    onError = { msg ->
                        binding.btnSaveEquipment.isEnabled = true
                        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }

        // delete only appears in edit mode. we block deleting if someone is currently renting it
        binding.btnDeleteEquipment.setOnClickListener {
            val device = currentDevice ?: return@setOnClickListener
            if (device.occupied) {
                Toast.makeText(this, "Cannot delete an occupied device", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            binding.btnDeleteEquipment.isEnabled = false
            firebaseManager.deleteDevice(
                deviceId = device.id,
                onSuccess = {
                    Toast.makeText(this, "Equipment Deleted", Toast.LENGTH_SHORT).show()
                    finish()
                },
                onError = { msg ->
                    binding.btnDeleteEquipment.isEnabled = true
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                }
            )
        }

        // book mode: validates days, creates the reservation + marks device occupied in firebase (via batch),
        // then sends ONLY the new reservationId to Screen 3 and closes Screen 2 with finish()
        binding.btnReserve.setOnClickListener {
            val device = currentDevice
            val days = binding.etDuration.text.toString().toIntOrNull()

            if (device == null) {
                Toast.makeText(this, "Device is still loading", Toast.LENGTH_SHORT).show()
            } else if (days == null || days <= 0) {
                binding.etDuration.error = "Enter a valid rental duration"
            } else {
                binding.btnReserve.isEnabled = false
                // include any extra notes the user typed into description before reserving
                val deviceToBook = device.copy(
                    description = binding.etDescription.text.toString().trim()
                )
                firebaseManager.createReservation(
                    device = deviceToBook,
                    days = days,
                    onSuccess = { reservationId ->
                        Toast.makeText(this, "Reservation Confirmed", Toast.LENGTH_SHORT).show()
                        val intent = Intent(this, ReservationDetailsActivity::class.java)
                        intent.putExtra("reservationId", reservationId)
                        startActivity(intent)
                        finish()
                    },
                    onError = { msg ->
                        binding.btnReserve.isEnabled = true
                        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }

    private fun categoryFromSpinner(label: String): Categories {
        return when (label) {
            Categories.TOOLS.displayName -> Categories.TOOLS
            Categories.SPORTS_EQUIPMENT.displayName -> Categories.SPORTS_EQUIPMENT
            else -> Categories.ELECTRONICS
        }
    }
}
