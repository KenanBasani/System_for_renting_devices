package com.program.rentingsystem

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.program.rentingsystem.databinding.ItemDeviceBinding
import java.util.Locale

class DeviceAdapter(
    private var devices: List<Device>,
    private val onSelectClick: ((Device) -> Unit)? = null,
    private val onEditClick: ((Device) -> Unit)? = null
) : RecyclerView.Adapter<DeviceAdapter.DeviceViewHolder>() {

    private var selectedDeviceId: String? = null

    class DeviceViewHolder(val binding: ItemDeviceBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DeviceViewHolder {
        val binding = ItemDeviceBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return DeviceViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DeviceViewHolder, position: Int) {
        val device = devices[position]
        with(holder.binding) {
            tvEquipmentName.text = device.name
            tvEquipmentCategory.text = device.category.displayName
            tvEquipmentPrice.text = String.format(Locale.US, "%.2f€ / day", device.price)

            if (device.occupied) {
                tvAvailabilityStatus.text = "Occupied"
                tvAvailabilityStatus.setTextColor(
                    ContextCompat.getColor(root.context, R.color.status_occupied)
                )
            } else {
                tvAvailabilityStatus.text = "Available"
                tvAvailabilityStatus.setTextColor(
                    ContextCompat.getColor(root.context, R.color.status_available)
                )
            }

            val isSelected = device.id == selectedDeviceId
            val density = root.resources.displayMetrics.density
            root.strokeWidth = ((if (isSelected) 2 else 1) * density).toInt()
            root.strokeColor = ContextCompat.getColor(
                root.context,
                if (isSelected) R.color.card_selected_stroke else R.color.border_subtle
            )

            root.setOnClickListener {
                onSelectClick?.invoke(device)
            }

            btnEditDevice.setOnClickListener {
                onEditClick?.invoke(device)
            }
        }
    }

    override fun getItemCount(): Int = devices.size

    fun updateDevices(newDevices: List<Device>) {
        devices = newDevices
        notifyDataSetChanged()
    }

    fun setSelectedDeviceId(deviceId: String?) {
        selectedDeviceId = deviceId
        notifyDataSetChanged()
    }
}
