package com.example.newapp

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.newapp.databinding.ActivitySettingsBinding
//import com.example.newapp.EditProfileActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Apply window insets to header
        ViewCompat.setOnApplyWindowInsetsListener(binding.headerSection) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setupClickListeners()
    }

    private fun setupClickListeners() {
        binding.ivBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }

        binding.llNotifications.setOnClickListener { navigateToNotificationsSettings() }
        binding.llReminders.setOnClickListener { navigateToRemindersSettings() }
        binding.llPrivacy.setOnClickListener { showPrivacyDialog() }
        binding.llAbout.setOnClickListener { showAboutDialog() }
        binding.btnLogout.setOnClickListener { logoutUser() }
    }



    private fun navigateToNotificationsSettings() {
        startActivity(Intent(this, NotificationSettingsActivity::class.java))
    }

    private fun navigateToRemindersSettings() {
        startActivity(Intent(this, ReminderSettingsActivity::class.java))
    }

    private fun showPrivacyDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Privacy Policy")
            .setMessage("Your privacy settings will be here. Update later with actual content.")
            .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun showAboutDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle("About")
            .setMessage("App version: 1.0.0\nDeveloped by chaima\nThis app helps you manage your medicines and reminders.")
            .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun logoutUser() {
        auth.signOut()
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
