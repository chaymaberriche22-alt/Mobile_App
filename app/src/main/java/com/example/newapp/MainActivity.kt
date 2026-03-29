package com.example.newapp

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import android.view.animation.AnimationUtils
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.newapp.adappters.MedicineAdapter
import com.example.newapp.databinding.ActivityMainBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val db by lazy { FirebaseFirestore.getInstance() }

    private val medicineList = mutableListOf<MedicineAdapter.Medicine>()
    private lateinit var medicineAdapter: MedicineAdapter

    companion object {
        const val ADD_MEDICINE_REQUEST = 100
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Check if we need to cancel a missed reminder alarm (user clicked notification)
        val cancelAlarmId = intent.getIntExtra("CANCEL_ALARM_ID", -1)
        if (cancelAlarmId != -1) {
            val alarmManager = getSystemService(ALARM_SERVICE) as AlarmManager
            val missedIntent = Intent(this, MissedReminderReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                this,
                cancelAlarmId,
                missedIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }

        checkUserAuthentication()
        setupRecyclerView()
        setupClickListeners()
        setupBottomNavigation()
        updateDate()
        applyAnimations()
        loadMedicines()
    }

    private fun checkUserAuthentication() {
        if (auth.currentUser == null) navigateToLogin()
    }

    private fun setupRecyclerView() {
        medicineAdapter = MedicineAdapter(
            medicineList,
            showActions = false,
            onItemClick = { showStatusDialog(it) },
            onEditClick = {  },
            onDeleteClick = { }
        )

        binding.recyclerViewMedicines.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewMedicines.adapter = medicineAdapter
    }

    private fun setupClickListeners() {
        binding.fabAddMedicine.setOnClickListener {
            startActivityForResult(
                Intent(this, AddMedicineActivity::class.java),
                ADD_MEDICINE_REQUEST
            )
        }

        binding.ivProfile.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
    }

    private fun loadMedicines() {
        val uid = auth.currentUser?.uid ?: return
        db.collection("medicines")
            .whereEqualTo("userId", uid)
            .get()
            .addOnSuccessListener { result ->
                medicineList.clear()
                for (doc in result) {
                    val name = doc.getString("name") ?: ""
                    val dosage = doc.getString("dosage") ?: ""
                    val morningTime = doc.getString("morningTime")
                    val afternoonTime = doc.getString("afternoonTime")
                    val eveningTime = doc.getString("eveningTime")
                    val statusStr = doc.getString("status") ?: "PENDING"

                    val status = when (statusStr.uppercase(Locale.getDefault())) {
                        "TAKEN" -> MedicineAdapter.MedicineStatus.TAKEN
                        "MISSED" -> MedicineAdapter.MedicineStatus.MISSED
                        else -> MedicineAdapter.MedicineStatus.PENDING
                    }

                    val timeDisplay = morningTime ?: afternoonTime ?: eveningTime ?: "08:00"

                    val medicine = MedicineAdapter.Medicine(
                        id = doc.id,
                        name = name,
                        dosage = dosage,
                        time = timeDisplay,
                        status = status
                    )
                    medicineList.add(medicine)

                    // Schedule notifications for each time
                    morningTime?.let { scheduleMedicineNotification(doc.id, name, it) }
                    afternoonTime?.let { scheduleMedicineNotification(doc.id, name, it) }
                    eveningTime?.let { scheduleMedicineNotification(doc.id, name, it) }
                }
                medicineAdapter.notifyDataSetChanged()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to load medicines", Toast.LENGTH_SHORT).show()
            }
    }

    //  EDIT TIME
    private fun showEditTimeDialog(medicine: MedicineAdapter.Medicine) {
        val calendar = Calendar.getInstance()
        val timePicker = android.app.TimePickerDialog(
            this,
            { _, hour, minute ->
                val newTime = String.format("%02d:%02d", hour, minute)
                updateMedicineTime(medicine.id, newTime, medicine.name)
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            true
        )
        timePicker.show()
    }

    private fun updateMedicineTime(medicineId: String, newTime: String, medicineName: String) {
        db.collection("medicines")
            .document(medicineId)
            .update("morningTime", newTime) // adapt if necessary
            .addOnSuccessListener {
                Toast.makeText(this, "Time updated", Toast.LENGTH_SHORT).show()
                loadMedicines()
                scheduleMedicineNotification(medicineId, medicineName, newTime)
            }
            .addOnFailureListener {
                Toast.makeText(this, "Update failed", Toast.LENGTH_SHORT).show()
            }
    }

    //  DELETE
    private fun showDeleteConfirmation(medicine: MedicineAdapter.Medicine) {
        AlertDialog.Builder(this)
            .setTitle("Delete medicine")
            .setMessage("Are you sure you want to delete ${medicine.name}?")
            .setPositiveButton("Delete") { _, _ -> deleteMedicine(medicine.id) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteMedicine(medicineId: String) {
        db.collection("medicines")
            .document(medicineId)
            .delete()
            .addOnSuccessListener {
                Toast.makeText(this, "Medicine deleted", Toast.LENGTH_SHORT).show()
                loadMedicines()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Delete failed", Toast.LENGTH_SHORT).show()
            }
    }

    //  MARK AS TAKEN / MISSED
    private fun showStatusDialog(medicine: MedicineAdapter.Medicine) {
        val options = arrayOf("Taken", "Missed", "Pending")
        AlertDialog.Builder(this)
            .setTitle("Update Status for ${medicine.name}")
            .setItems(options) { _, which ->
                val newStatus = when (which) {
                    0 -> "TAKEN"
                    1 -> "MISSED"
                    else -> "PENDING"
                }
                updateMedicineStatus(medicine.id, newStatus)
            }
            .show()
    }

    private fun updateMedicineStatus(medicineId: String, status: String) {
        db.collection("medicines").document(medicineId)
            .update("status", status)
            .addOnSuccessListener {
                loadMedicines()
                Toast.makeText(this, "Status updated", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to update status", Toast.LENGTH_SHORT).show()
            }
    }

    //  Schedule notification for a medicine
    private fun scheduleMedicineNotification(medicineId: String, medicineName: String, time: String) {
        val parts = time.split(":")
        val hour = parts[0].toInt()
        val minute = parts[1].toInt()

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            if (before(Calendar.getInstance())) add(Calendar.DAY_OF_MONTH, 1)
        }

        val intent = Intent(this, MedicineAlarmReceiver::class.java).apply {
            putExtra("medicineName", medicineName)
            putExtra("medicineTime", time)
            putExtra("userId", auth.currentUser?.uid ?: "")
            putExtra("id", medicineId.hashCode())
        }

        val pendingIntent = PendingIntent.getBroadcast(
            this,
            medicineId.hashCode() + hour * 60 + minute, // unique ID per time
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = getSystemService(ALARM_SERVICE) as AlarmManager
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExact(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
                } else {
                    // Fallback to inexact alarm or request permission
                    alarmManager.set(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
                    // Optionally prompt user to allow exact alarms via intent (Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                }
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
            }
        } catch (e: SecurityException) {
            e.printStackTrace()
            Toast.makeText(this, "Permission required for precise reminders", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.selectedItemId = R.id.nav_home
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> true
                R.id.nav_medicines -> {
                    startActivity(Intent(this, MedicinesActivity::class.java))
                    true
                }
                R.id.nav_history -> {
                    startActivity(Intent(this, NotificationsActivity::class.java))
                    true
                }
                R.id.nav_settings -> {
                    startActivity(Intent(this, SettingsActivity::class.java))
                    true
                }
                else -> false
            }
        }
    }

    private fun updateDate() {
        val currentDate = SimpleDateFormat("EEEE, MMM dd", Locale.getDefault()).format(Date())
        binding.tvDate.text = currentDate
    }

    private fun applyAnimations() {
        try {
            binding.headerContainer.startAnimation(AnimationUtils.loadAnimation(this, R.anim.fade_slide_down))
            binding.calendarCard.startAnimation(AnimationUtils.loadAnimation(this, R.anim.fade_slide_up))
        } catch (e: Exception) { e.printStackTrace() }
    }

    private fun navigateToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    override fun onResume() {
        super.onResume()
        loadMedicines()
    }
}
