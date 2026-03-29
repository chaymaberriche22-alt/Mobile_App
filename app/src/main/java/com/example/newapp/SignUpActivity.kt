package com.example.newapp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.newapp.databinding.ActivitySignupBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class SignUpActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySignupBinding

    // Firebase
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivitySignupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Init Firebase
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        // Apply inset padding to background pattern
        ViewCompat.setOnApplyWindowInsetsListener(binding.backgroundPattern) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setupClickListeners()
    }

    private fun setupClickListeners() {
        binding.btnSignUp.setOnClickListener { handleSignUp() }
        binding.btnGoogleSignUp.setOnClickListener { handleGoogleSignUp() }
        binding.btnFacebookSignUp.setOnClickListener { handleFacebookSignUp() }
        binding.tvSignIn.setOnClickListener { navigateToLogin() }
        binding.ivBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
    }

    private fun handleSignUp() {
        if (!validateInputs()) return

        val fullName = binding.etFullName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim().lowercase()
        val phone = binding.etPhone.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()

        showLoading(true)

        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener {
                val user = auth.currentUser
                if (user == null) {
                    showLoading(false)
                    Toast.makeText(this, "Failed to get user ID", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                val userId = user.uid
                val userData = hashMapOf(
                    "id" to userId,
                    "fullName" to fullName,
                    "email" to email,
                    "phone" to phone,
                    "createdAt" to System.currentTimeMillis()
                )

                db.collection("users").document(userId)
                    .set(userData)
                    .addOnSuccessListener {
                        showLoading(false)
                        Toast.makeText(this, "Account created successfully!", Toast.LENGTH_SHORT).show()
                        navigateToMainActivity()
                    }
                    .addOnFailureListener { e ->
                        // Delete the auth user if Firestore save fails
                        user.delete()
                        showLoading(false)
                        Toast.makeText(this, "Failed to save user data: ${e.message}", Toast.LENGTH_LONG).show()
                    }
            }
            .addOnFailureListener { e ->
                showLoading(false)
                val errorMessage = when {
                    e.message?.contains("email address is already in use") == true ->
                        "This email is already registered"
                    e.message?.contains("network error") == true ->
                        "Network error. Please check your connection"
                    else -> e.message ?: "Sign up failed"
                }
                Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
            }
    }

    private fun handleGoogleSignUp() {
        Toast.makeText(this, "Google sign up coming soon!", Toast.LENGTH_SHORT).show()
    }

    private fun handleFacebookSignUp() {
        Toast.makeText(this, "Facebook sign up coming soon!", Toast.LENGTH_SHORT).show()
    }

    private fun validateInputs(): Boolean {
        var valid = true

        // Clear previous errors
        binding.tilFullName.error = null
        binding.tilEmail.error = null
        binding.tilPhone.error = null
        binding.tilPassword.error = null
        binding.tilConfirmPassword.error = null

        val fullName = binding.etFullName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val phone = binding.etPhone.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()
        val confirmPassword = binding.etConfirmPassword.text.toString().trim()

        // Validate full name
        if (fullName.isEmpty()) {
            binding.tilFullName.error = "Full name is required"
            valid = false
        } else if (fullName.length < 2) {
            binding.tilFullName.error = "Name must be at least 2 characters"
            valid = false
        }

        // Validate email
        if (email.isEmpty()) {
            binding.tilEmail.error = "Email is required"
            valid = false
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = "Please enter a valid email"
            valid = false
        }

        // Validate phone
        if (phone.isEmpty()) {
            binding.tilPhone.error = "Phone number is required"
            valid = false
        } else if (!phone.matches(Regex("^\\d{8,}$"))) {
            binding.tilPhone.error = "Phone must be at least 8 digits"
            valid = false
        }

        // Validate password
        if (password.isEmpty()) {
            binding.tilPassword.error = "Password is required"
            valid = false
        } else if (password.length < 6) {
            binding.tilPassword.error = "Password must be at least 6 characters"
            valid = false
        }

        // Validate confirm password
        if (confirmPassword.isEmpty()) {
            binding.tilConfirmPassword.error = "Please confirm your password"
            valid = false
        } else if (password != confirmPassword) {
            binding.tilConfirmPassword.error = "Passwords do not match"
            valid = false
        }

        return valid
    }

    private fun showLoading(show: Boolean) {
        binding.progressBar.visibility = if (show) View.VISIBLE else View.GONE
        binding.btnSignUp.isEnabled = !show
        binding.btnGoogleSignUp.isEnabled = !show
        binding.btnFacebookSignUp.isEnabled = !show

        binding.etFullName.isEnabled = !show
        binding.etEmail.isEnabled = !show
        binding.etPhone.isEnabled = !show
        binding.etPassword.isEnabled = !show
        binding.etConfirmPassword.isEnabled = !show
    }

    private fun navigateToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        startActivity(intent)
        finish()
    }

    private fun navigateToMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}