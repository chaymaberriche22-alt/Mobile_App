package com.example.newapp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.newapp.databinding.ActivityLoginBinding
import com.google.firebase.auth.FirebaseAuth

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Adjust padding for system bars safely
        try {
            binding.scrollView?.let { scrollView ->
                ViewCompat.setOnApplyWindowInsetsListener(scrollView) { v, insets ->
                    val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
                    v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
                    insets
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Initialize Firebase safely
        try {
            auth = FirebaseAuth.getInstance()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Firebase initialization error", Toast.LENGTH_LONG).show()
        }

        setupClickListeners()
    }

    private fun setupClickListeners() {
        binding.btnLogin.setOnClickListener { handleLogin() }
        binding.btnGoogleLogin.setOnClickListener { handleGoogleLogin() }
        binding.btnFacebookLogin.setOnClickListener { handleFacebookLogin() }
        binding.tvForgotPassword.setOnClickListener { handleForgotPassword() }
        binding.tvSignUp.setOnClickListener { handleSignUp() }
    }

    private fun handleLogin() {
        if (!validateInputs()) return

        val email = binding.etEmail.text.toString().trim().lowercase()
        val password = binding.etPassword.text.toString().trim()

        showLoading(true)

        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener {
                showLoading(false)
                Toast.makeText(this, "Login successful!", Toast.LENGTH_SHORT).show()
                navigateToMainActivity()
            }
            .addOnFailureListener { e ->
                showLoading(false)
                Toast.makeText(this, "Login failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
    }

    private fun handleGoogleLogin() {
        Toast.makeText(this, "Google login coming soon!", Toast.LENGTH_SHORT).show()
    }

    private fun handleFacebookLogin() {
        Toast.makeText(this, "Facebook login coming soon!", Toast.LENGTH_SHORT).show()
    }

    private fun handleForgotPassword() {
        Toast.makeText(this, "Feature coming soon!", Toast.LENGTH_SHORT).show()
    }

    private fun handleSignUp() {
        startActivity(Intent(this, SignUpActivity::class.java))
        finish()
    }

    private fun validateInputs(): Boolean {
        var isValid = true

        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()

        binding.tilEmail.error = null
        binding.tilPassword.error = null

        if (email.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = "Please enter a valid email"
            isValid = false
        }

        if (password.isEmpty()) {
            binding.tilPassword.error = "Password is required"
            isValid = false
        }

        return isValid
    }

    private fun showLoading(show: Boolean) {
        binding.progressBar.visibility = if (show) View.VISIBLE else View.GONE
        binding.btnLogin.isEnabled = !show
        binding.btnGoogleLogin.isEnabled = !show
        binding.btnFacebookLogin.isEnabled = !show
        binding.etEmail.isEnabled = !show
        binding.etPassword.isEnabled = !show
    }

    private fun navigateToMainActivity() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
