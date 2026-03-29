package com.example.newapp

import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.example.newapp.databinding.ActivityReminderSettingsBinding

class ReminderSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReminderSettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityReminderSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val prefs = getSharedPreferences("settings", MODE_PRIVATE)

        binding.ivBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }

        // Load saved state
        binding.switchReminders.isChecked = prefs.getBoolean("reminders_enabled", true)

        binding.switchReminders.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("reminders_enabled", isChecked).apply()
            Toast.makeText(this, "Reminders ${if (isChecked) "ON" else "OFF"}", Toast.LENGTH_SHORT).show()
        }
    }
}