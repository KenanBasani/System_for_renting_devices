package com.program.rentingsystem

import android.annotation.SuppressLint
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.program.rentingsystem.databinding.ActivityReservationDetailsBinding
import java.util.Locale

class ReservationDetailsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReservationDetailsBinding

    //\ same FirebaseManager + ID-only Intent pattern from Screens 1 & 2
    private val firebaseManager = FirebaseManager()
    private var currentReservation: Reservation? = null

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

        // Screen 1 (via View Reservation) or Screen 2 (after Confirm Reservation) only sends us reservationId
        // we pull the full reservation doc from firestore instead of passing 4 separate extras like before
        val reservationId = intent.getStringExtra("reservationId").orEmpty()
        if (reservationId.isBlank()) {
            Toast.makeText(this, "Reservation not found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // disable Return/Cancel until the reservation finishes loading so u cant click them on null data
        binding.btnReturnEquipment.isEnabled = false
        binding.btnCancelReservation.isEnabled = false

        firebaseManager.getReservationById(
            reservationId = reservationId,
            onSuccess = { reservation ->
                if (reservation == null) {
                    Toast.makeText(this, "Reservation not found", Toast.LENGTH_SHORT).show()
                    finish()
                    return@getReservationById
                }

                currentReservation = reservation
                binding.tvEquipmentName.text = reservation.deviceName
                binding.tvCategory.text = "Category: ${reservation.category.displayName}"
                binding.tvDescription.text = "Description: ${reservation.description}"
                binding.tvDuration.text = "Rental Duration: ${reservation.days} days"
                binding.tvStatus.text = "Status: ${reservation.status}"
                binding.tvPayment.text = String.format(Locale.US, "Total Expense: %.2f€", reservation.totalPayment)

                // only enable Return & Cancel if its still actively Reserved (if already Returned/Cancelled, keep locked)
                val isActive = reservation.status == "Reserved"
                binding.btnReturnEquipment.isEnabled = isActive
                binding.btnCancelReservation.isEnabled = isActive
            },
            onError = { msg ->
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            }
        )

        // both Return and Cancel call updateReservationStatus(), which updates the reservation AND flips
        // occupied = false on the device in one batch (see FirebaseManager) so MainActivity shows Available again
        binding.btnReturnEquipment.setOnClickListener {
            val reservation = currentReservation ?: return@setOnClickListener
            binding.btnReturnEquipment.isEnabled = false
            binding.btnCancelReservation.isEnabled = false

            firebaseManager.updateReservationStatus(
                reservationId = reservation.id,
                deviceId = reservation.deviceId,
                newStatus = "Returned",
                onSuccess = {
                    binding.tvStatus.text = "Status: Returned"
                    Toast.makeText(this, "Equipment returned successfully", Toast.LENGTH_SHORT).show()
                },
                onError = { msg ->
                    binding.btnReturnEquipment.isEnabled = true
                    binding.btnCancelReservation.isEnabled = true
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                }
            )
        }

        binding.btnCancelReservation.setOnClickListener {
            val reservation = currentReservation ?: return@setOnClickListener
            binding.btnReturnEquipment.isEnabled = false
            binding.btnCancelReservation.isEnabled = false

            firebaseManager.updateReservationStatus(
                reservationId = reservation.id,
                deviceId = reservation.deviceId,
                newStatus = "Cancelled",
                onSuccess = {
                    binding.tvStatus.text = "Status: Cancelled"
                    binding.tvPayment.text = "Total Expense: 0.00€"
                    Toast.makeText(this, "Reservation cancelled", Toast.LENGTH_SHORT).show()
                },
                onError = { msg ->
                    binding.btnReturnEquipment.isEnabled = true
                    binding.btnCancelReservation.isEnabled = true
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                }
            )
        }

        // plain finish() is all we need now! Screen 2 already closed itself after booking (or we came
        // straight from Screen 1), so finish() drops u right back to MainActivity where onResume() reloads firebase
        binding.btnGoBack.setOnClickListener {
            finish()
        }
    }
}
