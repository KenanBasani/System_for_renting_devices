package com.program.rentingsystem

import android.content.Intent
import android.os.Bundle
import android.widget.SearchView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.program.rentingsystem.databinding.ActivityMainBinding
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    // OK so this is Screen 1 (the main hub). Instead of hardcoding devices in a list here,
    // we create one FirebaseManager object that talks to Firestore for us (check FirebaseManager.kt for how it works).
    // allDevices starts empty and gets filled from firebase whenever the screen opens/resumes
    private val firebaseManager = FirebaseManager()
    private var allDevices: List<Device> = emptyList()

    // we use hasCheckedSeed so fillDevices() only runs the VERY first time the app launches
    // every other time u come back to MainActivity, onResume just calls loadDevices() directly
    private var hasCheckedSeed = false

    private lateinit var deviceAdapter: DeviceAdapter

    private var selectedDevice: Device? = null
    private var currentSearchQuery: String = ""
    private var currentFilterId: Int = R.id.rbAll

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // card tap just selects the device (highlights border + updates bottom bar)
        // edit button on the card selects it AND opens Screen 2 in "edit" mode with its firestore id
        deviceAdapter = DeviceAdapter(
            devices = allDevices,
            onSelectClick = { device ->
                updateSelectedDevice(device)
            },
            onEditClick = { device ->
                updateSelectedDevice(device)
                openEquipmentForm("edit", device.id)
            }
        )
        binding.rvDevices.layoutManager = LinearLayoutManager(this)
        binding.rvDevices.adapter = deviceAdapter

        // add equipment opens Screen 2 in "add" mode with no deviceId since it doesnt exist yet
        binding.btnAddEquipment.setOnClickListener {
            openEquipmentForm("add", null)
        }

        // bottom button does 2 things depending on if the selected device is free or occupied:
        // - if nothing is selected -> tell user to pick one first
        // - if it IS occupied -> ask firebase for its active reservation and jump straight to Screen 3 so u can return/cancel it
        // - if it is available -> open Screen 2 in "book" mode with its deviceId
        binding.btnBook.setOnClickListener {
            val device = selectedDevice
            if (device == null) {
                Toast.makeText(this, "Select a device first", Toast.LENGTH_SHORT).show()
            } else if (device.occupied) {
                firebaseManager.getActiveReservationByDeviceId(
                    deviceId = device.id,
                    onSuccess = { reservation ->
                        if (reservation != null) {
                            val intent = Intent(this, ReservationDetailsActivity::class.java)
                            intent.putExtra("reservationId", reservation.id)
                            startActivity(intent)
                        } else {
                            Toast.makeText(this, "${device.name} is occupied (no active reservation found)", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onError = { msg ->
                        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                    }
                )
            } else {
                openEquipmentForm("book", device.id)
            }
        }

        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                currentSearchQuery = query.orEmpty()
                applyFilters()
                binding.searchView.clearFocus()
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                currentSearchQuery = newText.orEmpty()
                applyFilters()
                return true
            }
        })

        binding.radioGroupFilter.setOnCheckedChangeListener { _, checkedId ->
            currentFilterId = checkedId
            applyFilters()
        }
    }

    // onResume runs right after onCreate AND every single time u come back from Screen 2 or Screen 3
    // Screen 2/3 just writes to firebase and calls finish(), then onResume here pulls the fresh list automatically
    override fun onResume() {
        super.onResume()
        if (!hasCheckedSeed) {
            hasCheckedSeed = true
            firebaseManager.fillDevices(
                onSuccess = { loadDevices() },
                onError = { msg ->
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                }
            )
        } else {
            loadDevices()
        }
    }

    // pulls every device from firebase, updates allDevices, syncs the bottom bar in case the selected device
    // was edited/deleted/booked/returned, and re-runs applyFilters() so search + radio filter stay applied
    private fun loadDevices() {
        firebaseManager.getAllDevices(
            onSuccess = { devices ->
                allDevices = devices
                val currentSelectedId = selectedDevice?.id
                if (currentSelectedId != null) {
                    val refreshed = allDevices.firstOrNull { it.id == currentSelectedId }
                    if (refreshed != null) {
                        updateSelectedDevice(refreshed)
                    } else {
                        clearSelectedDevice()
                    }
                }
                applyFilters()
            },
            onError = { msg ->
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            }
        )
    }

    // because we have firestore now, we ONLY pass "mode" and "deviceId" in the Intent instead of packing
    // name/category/price/description/occupied. Screen 2 just takes that deviceId and reads the real doc from firebase
    private fun openEquipmentForm(mode: String, deviceId: String?) {
        val intent = Intent(this, EquipmentFormActivity::class.java)
        intent.putExtra("mode", mode)
        if (deviceId != null) {
            intent.putExtra("deviceId", deviceId)
        }
        startActivity(intent)
    }

    private fun updateSelectedDevice(device: Device) {
        selectedDevice = device
        binding.tvSelectedDevice.text = device.name
        binding.tvTotalPrice.text = String.format(Locale.US, "%.2f€ / day", device.price)
        binding.btnBook.text = if (device.occupied) "View Reservation" else "Book"
        deviceAdapter.setSelectedDeviceId(device.id)
    }

    private fun clearSelectedDevice() {
        selectedDevice = null
        binding.tvSelectedDevice.text = "No equipment selected"
        binding.tvTotalPrice.text = "0.00€ / day"
        binding.btnBook.text = "Book"
        deviceAdapter.setSelectedDeviceId(null)
    }

    private fun applyFilters() {
        val query = currentSearchQuery.trim().lowercase(Locale.getDefault())
        val filtered = allDevices.filter { device ->
            val matchesFilter = when (currentFilterId) {
                R.id.rbElectronics -> device.category == Categories.ELECTRONICS
                R.id.rbTools -> device.category == Categories.TOOLS
                R.id.rbSports -> device.category == Categories.SPORTS_EQUIPMENT
                R.id.rbAvailable -> !device.occupied
                else -> true
            }
            val matchesQuery = query.isEmpty() ||
                device.name.lowercase(Locale.getDefault()).contains(query) ||
                device.category.displayName.lowercase(Locale.getDefault()).contains(query)

            matchesFilter && matchesQuery
        }
        deviceAdapter.updateDevices(filtered)
    }
}
