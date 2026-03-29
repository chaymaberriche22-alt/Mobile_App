package com.example.newapp

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.newapp.adappters.NotificationAdapter
import com.example.newapp.databinding.ActivityNotificationsBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class NotificationsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNotificationsBinding
    private lateinit var notificationAdapter: NotificationAdapter
    private val notificationsList = mutableListOf<NotificationAdapter.Notification>()

    private val auth by lazy { FirebaseAuth.getInstance() }
    private val db by lazy { FirebaseFirestore.getInstance() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityNotificationsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.headerSection) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setupRecyclerView()
        setupClickListeners()
        loadNotifications()
    }

    private fun setupClickListeners() {
        binding.ivBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        binding.tvMarkAllRead.setOnClickListener { markAllAsRead() }
    }

    private fun setupRecyclerView() {
        notificationAdapter = NotificationAdapter(notificationsList) { notification ->
            handleNotificationClick(notification)
        }
        binding.recyclerViewNotifications.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewNotifications.adapter = notificationAdapter
    }

    private fun loadNotifications() {
        val uid = auth.currentUser?.uid ?: return
        binding.progressBar.visibility = View.VISIBLE

        db.collection("notifications")
            .whereEqualTo("userId", uid)
            .orderBy("timestamp")
            .get()
            .addOnSuccessListener { result ->
                notificationsList.clear()
                for (doc in result) {
                    val typeStr = doc.getString("type") ?: "MEDICINE_REMINDER"
                    val type = try {
                        NotificationAdapter.NotificationType.valueOf(typeStr)
                    } catch (e: Exception) {
                        NotificationAdapter.NotificationType.MEDICINE_REMINDER
                    }

                    notificationsList.add(
                        NotificationAdapter.Notification(
                            id = doc.id,
                            title = doc.getString("title") ?: "",
                            message = doc.getString("message") ?: "",
                            time = doc.getString("time") ?: "",
                            type = type,
                            isRead = doc.getBoolean("isRead") ?: false
                        )
                    )
                }
                notificationAdapter.notifyDataSetChanged()
                updateEmptyState()
                binding.progressBar.visibility = View.GONE
            }
            .addOnFailureListener { e ->
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this, e.message ?: "Failed to load notifications", Toast.LENGTH_LONG).show()
            }
    }

    private fun updateEmptyState() {
        val isEmpty = notificationsList.isEmpty()
        binding.emptyState.visibility = if (isEmpty) View.VISIBLE else View.GONE
        binding.recyclerViewNotifications.visibility = if (isEmpty) View.GONE else View.VISIBLE
    }

    private fun markAllAsRead() {
        val uid = auth.currentUser?.uid ?: return
        binding.progressBar.visibility = View.VISIBLE

        db.collection("notifications")
            .whereEqualTo("userId", uid)
            .whereEqualTo("isRead", false)
            .get()
            .addOnSuccessListener { result ->
                if (result.isEmpty) {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, "No unread notifications", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                val batch = db.batch()
                for (doc in result) {
                    batch.update(doc.reference, "isRead", true)
                }

                batch.commit()
                    .addOnSuccessListener {
                        notificationsList.forEach { it.isRead = true }
                        notificationAdapter.notifyDataSetChanged()
                        binding.progressBar.visibility = View.GONE
                        Toast.makeText(this, "All notifications marked as read", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener { e ->
                        binding.progressBar.visibility = View.GONE
                        Toast.makeText(this, e.message ?: "Failed to update notifications", Toast.LENGTH_LONG).show()
                    }
            }
            .addOnFailureListener { e ->
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this, e.message ?: "Failed to fetch notifications", Toast.LENGTH_LONG).show()
            }
    }

    private fun handleNotificationClick(notification: NotificationAdapter.Notification) {
        val index = notificationsList.indexOf(notification)
        if (!notification.isRead) {
            notification.isRead = true
            notificationAdapter.notifyItemChanged(index)
        }

        // Mettre à jour Firestore
        db.collection("notifications").document(notification.id)
            .update("isRead", true)
            .addOnFailureListener { e ->
                Toast.makeText(this, e.message ?: "Failed to mark notification as read", Toast.LENGTH_SHORT).show()
            }

        // TODO: naviguer vers l’écran correspondant à la notification
        Toast.makeText(this, notification.title, Toast.LENGTH_SHORT).show()
    }
}
