package com.program.rentingsystem

import android.content.Intent
import android.os.Bundle
import android.widget.SearchView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.program.rentingsystem.databinding.ActivityMainBinding
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val allDevices = mutableListOf(
        Device(1, "Bosch Power Drill", occupied = false, price = 10.0, category = Categories.TOOLS),
        Device(2, "MacBook Pro 14\"", occupied = false, price = 15.0, category = Categories.ELECTRONICS),
        Device(3, "Mountain Bike", occupied = true, price = 5.0, category = Categories.SPORTS_EQUIPMENT)
    )
    private var nextDeviceId = 4

    private lateinit var deviceAdapter: DeviceAdapter

    private var selectedDevice: Device? = null
    private var currentSearchQuery: String = ""
    private var currentFilterId: Int = R.id.rbAll

    private val equipmentFormLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val data = result.data ?: return@registerForActivityResult
            val deviceId = data.getIntExtra(EquipmentFormActivity.EXTRA_DEVICE_ID, -1)
            val name = data.getStringExtra(EquipmentFormActivity.EXTRA_DEVICE_NAME).orEmpty()
            val categoryName = data.getStringExtra(EquipmentFormActivity.EXTRA_DEVICE_CATEGORY)
            val description = data.getStringExtra(EquipmentFormActivity.EXTRA_DEVICE_DESCRIPTION).orEmpty()

            if (name.isBlank()) return@registerForActivityResult

            val category = Categories.fromDisplayName(categoryName)
            val price = category.dailyRate

            if (deviceId == -1) {
                val newDevice = Device(
                    id = nextDeviceId++,
                    name = name,
                    occupied = false,
                    price = price,
                    category = category,
                    description = description
                )
                allDevices.add(newDevice)
            } else {
                val index = allDevices.indexOfFirst { it.id == deviceId }
                if (index >= 0) {
                    val existing = allDevices[index]
                    val updated = existing.copy(
                        name = name,
                        price = price,
                        category = category,
                        description = description
                    )
                    allDevices[index] = updated
                    if (selectedDevice?.id == deviceId) {
                        updateSelectedDevice(updated)
                    }
                }
            }
            applyFilters()
        }
    }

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

        deviceAdapter = DeviceAdapter(
            devices = allDevices.toList(),
            onSelectClick = { device ->
                updateSelectedDevice(device)
            },
            onEditClick = { device ->
                updateSelectedDevice(device)
                openEquipmentForm(EquipmentFormActivity.MODE_EDIT, device)
            }
        )
        binding.rvDevices.layoutManager = LinearLayoutManager(this)
        binding.rvDevices.adapter = deviceAdapter

        binding.btnAddEquipment.setOnClickListener {
            openEquipmentForm(EquipmentFormActivity.MODE_ADD, null)
        }

        binding.btnBook.setOnClickListener {
            val device = selectedDevice
            if (device != null && device.occupied) {
                Toast.makeText(this, "${device.name} is currently occupied", Toast.LENGTH_SHORT).show()
            } else {
                openEquipmentForm(EquipmentFormActivity.MODE_BOOK, device)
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

    private fun openEquipmentForm(mode: String, device: Device?) {
        val intent = Intent(this, EquipmentFormActivity::class.java).apply {
            putExtra(EquipmentFormActivity.EXTRA_MODE, mode)
            if (device != null) {
                putExtra(EquipmentFormActivity.EXTRA_DEVICE_ID, device.id)
                putExtra(EquipmentFormActivity.EXTRA_DEVICE_NAME, device.name)
                putExtra(EquipmentFormActivity.EXTRA_DEVICE_CATEGORY, device.category.displayName)
                putExtra(EquipmentFormActivity.EXTRA_DEVICE_DESCRIPTION, device.description)
                putExtra(EquipmentFormActivity.EXTRA_DEVICE_OCCUPIED, device.occupied)
            }
        }
        equipmentFormLauncher.launch(intent)
    }

    private fun updateSelectedDevice(device: Device) {
        selectedDevice = device
        binding.tvSelectedDevice.text = device.name
        binding.tvTotalPrice.text = String.format(Locale.US, "%.2f€ / day", device.price)
        deviceAdapter.setSelectedDeviceId(device.id)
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
