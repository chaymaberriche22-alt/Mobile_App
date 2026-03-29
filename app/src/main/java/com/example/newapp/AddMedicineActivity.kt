package com.example.newapp

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.newapp.databinding.ActivityAddMedicineBinding
import com.example.newapp.models.Medicine
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.*

class AddMedicineActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddMedicineBinding
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private var selectedFrequency = 1
    private var morningTime = "08:00"
    private var afternoonTime = "14:00"
    private var eveningTime = "20:00"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityAddMedicineBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.headerSection) { v, insets ->
            val sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(sysBars.left, sysBars.top, sysBars.right, v.paddingBottom)
            insets
        }

        // Android 13+ notifications permission
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
            }
        }

        setupUI()
    }

    private fun setupUI() {
        binding.btnAddMedicine.setOnClickListener { saveMedicine() }
        binding.tvSave.setOnClickListener { saveMedicine() }
        binding.ivBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }

        binding.btnOnce.setOnClickListener { selectFrequency(1) }
        binding.btnTwice.setOnClickListener { selectFrequency(2) }
        binding.btnThrice.setOnClickListener { selectFrequency(3) }

        selectFrequency(1)
    }

    private fun selectFrequency(freq: Int) {
        selectedFrequency = freq
        val buttons = listOf(binding.btnOnce, binding.btnTwice, binding.btnThrice)
        buttons.forEach {
            it.backgroundTintList = null
            it.setTextColor(getColor(R.color.primary))
        }
        val selectedBtn = when (freq) {
            1 -> binding.btnOnce
            2 -> binding.btnTwice
            else -> binding.btnThrice
        }
        selectedBtn.backgroundTintList = getColorStateList(R.color.primary)
        selectedBtn.setTextColor(getColor(R.color.white))
        updateTimeContainer()
    }

    private fun updateTimeContainer() {
        binding.timeContainer.removeAllViews()
        when (selectedFrequency) {
            1 -> addTimeItem("Morning", morningTime) { morningTime = it }
            2 -> {
                addTimeItem("Morning", morningTime) { morningTime = it }
                addTimeItem("Evening", eveningTime) { eveningTime = it }
            }
            3 -> {
                addTimeItem("Morning", morningTime) { morningTime = it }
                addTimeItem("Afternoon", afternoonTime) { afternoonTime = it }
                addTimeItem("Evening", eveningTime) { eveningTime = it }
            }
        }
    }

    private fun addTimeItem(label: String, time: String, onSelect: (String) -> Unit) {
        val view = layoutInflater.inflate(R.layout.item_time_selection, binding.timeContainer, false)
        val tvLabel = view.findViewById<TextView>(R.id.tvTimeLabel)
        val tvTime = view.findViewById<TextView>(R.id.tvTimeValue)
        tvLabel.text = label
        tvTime.text = time
        tvTime.setOnClickListener {
            showTimePicker(time) { selected ->
                tvTime.text = selected
                onSelect(selected)
            }
        }
        binding.timeContainer.addView(view)
    }

    private fun showTimePicker(currentTime: String, callback: (String) -> Unit) {
        val (h, m) = currentTime.split(":").map { it.toInt() }
        TimePickerDialog(this, { _, hour, minute ->
            callback(String.format("%02d:%02d", hour, minute))
        }, h, m, true).show()
    }

    private fun saveMedicine() {
        if (!validateInputs()) return
        showLoading(true)

        val uid = auth.currentUser?.uid ?: run {
            Toast.makeText(this, "User not signed in", Toast.LENGTH_SHORT).show()
            showLoading(false)
            return
        }

        val id = db.collection("medicines").document().id
        val medicine = Medicine(
            id = id,
            userId = uid,
            name = binding.etMedicineName.text.toString().trim(),
            dosage = binding.etDosage.text.toString().trim(),
            morningTime = morningTime,
            afternoonTime = if (selectedFrequency == 3) afternoonTime else null,
            eveningTime = if (selectedFrequency >= 2) eveningTime else null,
            status = "PENDING"
        )

        db.collection("medicines").document(id)
            .set(medicine)
            .addOnSuccessListener {
                showLoading(false)
                Toast.makeText(this, "Medicine added successfully", Toast.LENGTH_SHORT).show()

                // Schedule notifications
                scheduleMedicineNotification(medicine.name, morningTime, id.hashCode())
                if (selectedFrequency >= 2)
                    scheduleMedicineNotification(medicine.name, eveningTime, (id + "evening").hashCode())
                if (selectedFrequency == 3)
                    scheduleMedicineNotification(medicine.name, afternoonTime, (id + "afternoon").hashCode())

                setResult(RESULT_OK)
                finish()
            }
            .addOnFailureListener {
                showLoading(false)
                Toast.makeText(this, "Error saving medicine", Toast.LENGTH_SHORT).show()
            }
    }

    private fun validateInputs(): Boolean {
        binding.tilMedicineName.error = null
        binding.tilDosage.error = null
        if (binding.etMedicineName.text.toString().trim().isEmpty()) {
            binding.tilMedicineName.error = "Required"
            return false
        }
        if (binding.etDosage.text.toString().trim().isEmpty()) {
            binding.tilDosage.error = "Required"
            return false
        }
        return true
    }

    private fun scheduleMedicineNotification(medicineName: String, time: String, uniqueId: Int) {
        val (hour, minute) = time.split(":").map { it.toInt() }
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            if (before(Calendar.getInstance())) add(Calendar.DATE, 1)
        }

        val intent = Intent(this, MedicineAlarmReceiver::class.java).apply {
            putExtra("medicineName", medicineName)
            putExtra("medicineTime", time)
            putExtra("userId", auth.currentUser?.uid ?: "")
            putExtra("id", uniqueId)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            this,
            uniqueId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = getSystemService(ALARM_SERVICE) as AlarmManager
        alarmManager.setRepeating(
            AlarmManager.RTC_WAKEUP,
            calendar.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    private fun showLoading(show: Boolean) {
        binding.progressBar.visibility = if (show) View.VISIBLE else View.GONE
        binding.btnAddMedicine.isEnabled = !show
        binding.tvSave.isEnabled = !show
    }
}
