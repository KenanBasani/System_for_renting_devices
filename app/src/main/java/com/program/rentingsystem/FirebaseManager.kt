package com.program.rentingsystem

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore

class FirebaseManager {



    //OK so the way this works is like this
    // auth and db are just key parts of firebase, firebaseauth (to access) and firestore db to get the database itself
    //ensureSignedIn is the first example, we can pass in 2 lambda functions as arguments, so we can call other mehtods
    //like if we had methods drawA, drawB, and chooseDrawing, we can pass in chooseDrawing( onReady = {drawA()}, onError = {drawB})
    // and in the code we can directly call those methods, so we can have in this specific case, onReady is what method we want to use, onError can be left
    //blank because the default value is {}.
    // If the auth succeeds, we execute the OnReady method, if it fails we execute onError


    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    // Auth
    fun ensureSignedIn(
        onReady: () -> Unit,
        onError: (String) -> Unit = {}
    ) {
        if (auth.currentUser != null) {
            onReady()
            return
        }

        auth.signInAnonymously()
            .addOnSuccessListener { onReady() }
            .addOnFailureListener { e ->
                onError(e.message ?: "Anonymous sign-in failed")
            }
    }

    // Ok i couldnt be bothered to make it all manually in firebase so heres a method that basically is there to make the db have
    // default devices once i tstarts the program
    fun fillDevices(
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        ensureSignedIn(
            onReady = {
                // the code below basically checks if it can get at most 1 document, since we need to check if colelction empty
                // and existing is the result we get back, and basically we are saying if at least one document does not exist
                // then we fill out data, but if it does exist already (!existing.isEmpty) we just call onSuccess() and exit
                // early so we dont keep duplicating the 5 devices every time the app opens.
                // if it IS empty, db.batch() bundles all 5 devices (each getting a new auto-id doc via devicesRef.document())
                // and batch.commit() sends all 5 to firestore at once instead of 5 separate requests
                val devicesRef = db.collection("devices")
                devicesRef.limit(1).get()
                    .addOnSuccessListener { existing ->
                        if (!existing.isEmpty) {
                            onSuccess()
                            return@addOnSuccessListener //u have to do this to exist addOnSuccessListener
                        }

                        //these are AI devices i could not make em up myself

                        val sampleDevices = listOf(
                            Device(
                                name = "Bosch Power Drill",
                                occupied = false,
                                price = Categories.TOOLS.dailyRate,
                                category = Categories.TOOLS,
                                description = "18V cordless hammer drill with battery pack"
                            ),
                            Device(
                                name = "MacBook Pro 14\"",
                                occupied = false,
                                price = Categories.ELECTRONICS.dailyRate,
                                category = Categories.ELECTRONICS,
                                description = "16GB RAM laptop with charger"
                            ),
                            Device(
                                name = "Mountain Bike",
                                occupied = false,
                                price = Categories.SPORTS_EQUIPMENT.dailyRate,
                                category = Categories.SPORTS_EQUIPMENT,
                                description = "29-inch aluminum trail bike with helmet"
                            ),
                            Device(
                                name = "Sony A7 IV Camera",
                                occupied = false,
                                price = Categories.ELECTRONICS.dailyRate,
                                category = Categories.ELECTRONICS,
                                description = "Full-frame mirrorless camera with 28-70mm lens"
                            ),
                            Device(
                                name = "DeWalt Circular Saw",
                                occupied = false,
                                price = Categories.TOOLS.dailyRate,
                                category = Categories.TOOLS,
                                description = "Cordless 184mm circular saw for wood cutting"
                            )
                        )

                        val batch = db.batch()
                        sampleDevices.forEach { device ->
                            val newDoc = devicesRef.document()
                            batch.set(newDoc, toDeviceMap(device))
                        }

                        batch.commit()
                            .addOnSuccessListener { onSuccess() }
                            .addOnFailureListener { e ->
                                onError(e.message ?: "Failed to fill devices")
                            }
                    }
                    .addOnFailureListener { e ->
                        onError(e.message ?: "Failed to check existing devices")
                    }
            },
            onError = onError
        )
    }


    // Most of the logic is similar, but we have here the same, onSUccess is a method thta can use the list of devices as parameter
    // and onError is a method that we might need but probably not
    // db.collection selects a collection, .get tried to pull the entire collection, addOnSuccessListener waits to see if get() succeeds, and
    // addOnFailureListener waits to see if get() fails
    // addOnSuccess calls another lambda method that sets devices to be a List map{ doc -> toDevice(doc)} just makes each
    // document turn into the a Device (private method at end)

    fun getAllDevices(
        onSuccess: (List<Device>) -> Unit,
        onError: (String) -> Unit = {}
    ) {
        ensureSignedIn(
            onReady = {
                db.collection("devices")
                    .get()
                    .addOnSuccessListener { result ->
                        val devices = result.documents.map { doc -> toDevice(doc) }
                        onSuccess(devices)
                    }
                    .addOnFailureListener { e ->
                        onError(e.message ?: "Failed to load devices")
                    }
            },
            onError = onError
        )
    }


    // we just add a deviceID here, and if it succeeds we check if the doc exists, since if it doesnt
    // find that document id, it just activates addOnSuccessListener but makes doc.exists() false.

    fun getDeviceById(
        deviceId: String,
        onSuccess: (Device?) -> Unit,
        onError: (String) -> Unit = {}
    ) {
        ensureSignedIn(
            onReady = {
                db.collection("devices")
                    .document(deviceId)
                    .get()
                    .addOnSuccessListener { doc ->
                        val device = if (doc.exists()) toDevice(doc) else null
                        onSuccess(device)
                    }
                    .addOnFailureListener { e ->
                        onError(e.message ?: "Failed to load device")
                    }
            },
            onError = onError
        )
    }


    // toDeviceMap just convers from device object to key value map firstore can save with .add or .update()

    fun addDevice(
        device: Device,
        onSuccess: (String) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        ensureSignedIn(
            onReady = {
                db.collection("devices")
                    .add(toDeviceMap(device))
                    .addOnSuccessListener { docRef ->
                        onSuccess(docRef.id)
                    }
                    .addOnFailureListener { e ->
                        onError(e.message ?: "Failed to add device")
                    }
            },
            onError = onError
        )
    }

    fun updateDevice(
        device: Device,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        if (device.id.isBlank()) {
            onError("Device ID is missing")
            return
        }

        ensureSignedIn(
            onReady = {
                db.collection("devices")
                    .document(device.id)
                    .update(toDeviceMap(device))
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener { e ->
                        onError(e.message ?: "Failed to update device")
                    }
            },
            onError = onError
        )
    }

    fun deleteDevice(
        deviceId: String,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        if (deviceId.isBlank()) {
            onError("Device ID is missing")
            return
        }

        ensureSignedIn(
            onReady = {
                db.collection("devices")
                    .document(deviceId)
                    .delete()
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener { e ->
                        onError(e.message ?: "Failed to delete device")
                    }
            },
            onError = onError
        )
    }

    // Reservations
    // here we use db.batch() across 2 different collections at once (reservations + devices)
    // so creating the reservation and setting occupied = true happen together. if one fails, neither gets saved
    // so the db never ends up with a reservation on a device that still says Available
    fun createReservation(
        device: Device,
        days: Int,
        onSuccess: (String) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        if (device.id.isBlank()) {
            onError("Device ID is missing")
            return
        }
        if (device.occupied) {
            onError("This device is already occupied")
            return
        }
        if (days <= 0) {
            onError("Rental duration must be at least 1 day")
            return
        }

        ensureSignedIn(
            onReady = {
                val newReservationRef = db.collection("reservations").document()
                val deviceRef = db.collection("devices").document(device.id)

                val reservation = Reservation(
                    id = newReservationRef.id,
                    deviceId = device.id,
                    deviceName = device.name,
                    category = device.category,
                    description = device.description,
                    days = days,
//                    CHANGED THE LAST CALC WITH THIS ONE TO INCLUDE POLYMORPHISM
//                    equipment.calculatePayment(days) ---- THIS WAS THE PART I CHANGED
                    totalPayment = device.category.equipment.calculatePayment(days),
                    status = "Reserved"
                )

                val batch = db.batch()
                batch.set(newReservationRef, toReservationMap(reservation))
                batch.update(deviceRef, "occupied", true)

                batch.commit()
                    .addOnSuccessListener { onSuccess(newReservationRef.id) }
                    .addOnFailureListener { e ->
                        onError(e.message ?: "Failed to create reservation")
                    }
            },
            onError = onError
        )
    }

    fun getReservationById(
        reservationId: String,
        onSuccess: (Reservation?) -> Unit,
        onError: (String) -> Unit = {}
    ) {
        if (reservationId.isBlank()) {
            onError("Reservation ID is missing")
            return
        }

        ensureSignedIn(
            onReady = {
                db.collection("reservations")
                    .document(reservationId)
                    .get()
                    .addOnSuccessListener { doc ->
                        val reservation = if (doc.exists()) toReservation(doc) else null
                        onSuccess(reservation)
                    }
                    .addOnFailureListener { e ->
                        onError(e.message ?: "Failed to load reservation")
                    }
            },
            onError = onError
        )
    }

    // whereEqualTo basically works like a SQL WHERE clause (just like in supabase)
    // chaining 2 whereEqualTo calls checks BOTH conditions: same deviceId AND status is still "Reserved"
    // limit(1) stops after finding the active one so we dont pull old returned/cancelled ones
    fun getActiveReservationByDeviceId(
        deviceId: String,
        onSuccess: (Reservation?) -> Unit,
        onError: (String) -> Unit = {}
    ) {
        if (deviceId.isBlank()) {
            onError("Device ID is missing")
            return
        }

        ensureSignedIn(
            onReady = {
                db.collection("reservations")
                    .whereEqualTo("deviceId", deviceId)
                    .whereEqualTo("status", "Reserved")
                    .limit(1)
                    .get()
                    .addOnSuccessListener { result ->
                        val doc = result.documents.firstOrNull()
                        val reservation = if (doc != null) toReservation(doc) else null
                        onSuccess(reservation)
                    }
                    .addOnFailureListener { e ->
                        onError(e.message ?: "Failed to find active reservation")
                    }
            },
            onError = onError
        )
    }

    // mutableMapOf lets us build a map we can add more fields to after creating it
    // so we always update "status", and ONLY if it was cancelled we also set totalPayment to 0.0
    // then in the same batch we flip occupied back to false on the device so others can rent it again
    fun updateReservationStatus(
        reservationId: String,
        deviceId: String,
        newStatus: String,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        if (reservationId.isBlank() || deviceId.isBlank()) {
            onError("Reservation ID and Device ID are required")
            return
        }

        ensureSignedIn(
            onReady = {
                val reservationRef = db.collection("reservations").document(reservationId)
                val deviceRef = db.collection("devices").document(deviceId)

                val reservationUpdates = mutableMapOf<String, Any>(
                    "status" to newStatus
                )
                if (newStatus == "Cancelled") {
                    reservationUpdates["totalPayment"] = 0.0
                }

                val batch = db.batch()
                batch.update(reservationRef, reservationUpdates)
                batch.update(deviceRef, "occupied", false)

                batch.commit()
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener { e ->
                        onError(e.message ?: "Failed to update reservation")
                    }
            },
            onError = onError
        )
    }

    private fun toDeviceMap(device: Device): Map<String, Any> {
        return hashMapOf(
            "name" to device.name,
            "occupied" to device.occupied,
            "price" to device.price,
            "category" to device.category.displayName,
            "description" to device.description
        )
    }

    private fun toDevice(doc: DocumentSnapshot): Device {
        val category = parseCategory(doc.getString("category"))
        return Device(
            id = doc.id,
            name = doc.getString("name").orEmpty(),
            occupied = doc.getBoolean("occupied") ?: false,
            price = doc.getDouble("price") ?: category.dailyRate,
            category = category,
            description = doc.getString("description").orEmpty()
        )
    }

    private fun toReservationMap(reservation: Reservation): Map<String, Any> {
        return hashMapOf(
            "deviceId" to reservation.deviceId,
            "deviceName" to reservation.deviceName,
            "category" to reservation.category.displayName,
            "description" to reservation.description,
            "days" to reservation.days,
            "totalPayment" to reservation.totalPayment,
            "status" to reservation.status
        )
    }

    // firestore doesnt have getInt(), it stores whole numbers as Long, so we use getLong()?.toInt() ?: 0
    private fun toReservation(doc: DocumentSnapshot): Reservation {
        val category = parseCategory(doc.getString("category"))
        return Reservation(
            id = doc.id,
            deviceId = doc.getString("deviceId").orEmpty(),
            deviceName = doc.getString("deviceName").orEmpty(),
            category = category,
            description = doc.getString("description").orEmpty(),
            days = doc.getLong("days")?.toInt() ?: 0,
            totalPayment = doc.getDouble("totalPayment") ?: 0.0,
            status = doc.getString("status") ?: "Reserved"
        )
    }

    private fun parseCategory(value: String?): Categories {
        return when (value) {
            Categories.TOOLS.displayName, Categories.TOOLS.name -> Categories.TOOLS
            Categories.SPORTS_EQUIPMENT.displayName, Categories.SPORTS_EQUIPMENT.name -> Categories.SPORTS_EQUIPMENT
            else -> Categories.ELECTRONICS
        }
    }
}
