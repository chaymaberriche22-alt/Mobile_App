package com.example.newapp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.newapp.adappters.MedicineAdapter
import com.example.newapp.databinding.ActivityMedicinesBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.*

class MedicinesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMedicinesBinding
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val db by lazy { FirebaseFirestore.getInstance() }
    
    // We reuse the existing adapter logic
    private val medicineList = mutableListOf<MedicineAdapter.Medicine>()
    private lateinit var medicineAdapter: MedicineAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMedicinesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.headerSection) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setupRecyclerView()
        setupBottomNavigation()
        loadMedicines()
    }

    private fun setupRecyclerView() {
        // Reuse adapter with full functionality (Edit, Delete, Click)
        medicineAdapter = MedicineAdapter(
            medicineList,
            showActions = true,
            onItemClick = {  },
            onEditClick = { showEditTimeDialog(it) },
            onDeleteClick = { showDeleteConfirmation(it) }
        )

        binding.recyclerViewMedicines.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewMedicines.adapter = medicineAdapter
    }

    private fun loadMedicines() {
        val uid = auth.currentUser?.uid ?: return
        binding.progressBar.visibility = View.VISIBLE
        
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
                }
                medicineAdapter.notifyDataSetChanged()
                binding.progressBar.visibility = View.GONE
                
                binding.tvEmptyState.visibility = if (medicineList.isEmpty()) View.VISIBLE else View.GONE
            }
            .addOnFailureListener {
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this, "Failed to load medicines", Toast.LENGTH_SHORT).show()
            }
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.selectedItemId = R.id.nav_medicines
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    startActivity(Intent(this, MainActivity::class.java))
                    finish() // Close this activity to avoid stack build up
                    true
                }
                R.id.nav_medicines -> true
                R.id.nav_history -> {
                    startActivity(Intent(this, NotificationsActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_settings -> {
                    startActivity(Intent(this, SettingsActivity::class.java))
                    finish()
                    true
                }
                else -> false
            }
        }
    }


    private fun showEditTimeDialog(medicine: MedicineAdapter.Medicine) {
        val calendar = Calendar.getInstance()
        val timePicker = android.app.TimePickerDialog(
            this,
            { _, hour, minute ->
                val newTime = String.format("%02d:%02d", hour, minute)
                updateMedicineTime(medicine.id, newTime)
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            true
        )
        timePicker.show()
    }

    private fun updateMedicineTime(medicineId: String, newTime: String) {
        // Simple update to "morningTime" for now, as in MainActivity
        db.collection("medicines")
            .document(medicineId)
            .update("morningTime", newTime) 
            .addOnSuccessListener {
                Toast.makeText(this, "Time updated", Toast.LENGTH_SHORT).show()
                loadMedicines()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Update failed", Toast.LENGTH_SHORT).show()
            }
    }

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
}
