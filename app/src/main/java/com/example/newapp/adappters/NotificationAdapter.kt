package com.example.newapp.adappters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.newapp.R
import com.example.newapp.databinding.ItemNotificationModernBinding

class NotificationAdapter(
    private val notifications: MutableList<Notification>,
    private val onItemClick: (Notification) -> Unit
) : RecyclerView.Adapter<NotificationAdapter.NotificationViewHolder>() {

    data class Notification(
        val id: String,
        val title: String,
        val message: String,
        val time: String,
        val type: NotificationType,
        var isRead: Boolean
    )

    enum class NotificationType {
        MEDICINE_REMINDER,
        MEDICINE_TAKEN,
        MISSED_DOSE,
        WEEKLY_REPORT
    }

    class NotificationViewHolder(
        val binding: ItemNotificationModernBinding
    ) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotificationViewHolder {
        val binding = ItemNotificationModernBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return NotificationViewHolder(binding)
    }

    override fun onBindViewHolder(holder: NotificationViewHolder, position: Int) {
        val notification = notifications[position]
        val binding = holder.binding

        binding.tvNotificationTitle.text = notification.title
        binding.tvNotificationMessage.text = notification.message
        binding.tvNotificationTime.text = notification.time

        binding.ivNotificationIcon.setImageResource(
            when (notification.type) {
                NotificationType.MEDICINE_REMINDER -> R.drawable.ic_alarm
                NotificationType.MEDICINE_TAKEN -> R.drawable.ic_pill
                NotificationType.MISSED_DOSE -> R.drawable.ic_notifications
                NotificationType.WEEKLY_REPORT -> R.drawable.ic_info
            }
        )

        binding.statusIndicator.visibility =
            if (notification.isRead) View.GONE else View.VISIBLE

        binding.cardView.alpha =
            if (notification.isRead) 0.7f else 1f

        binding.cardView.setOnClickListener {
            notification.isRead = true
            notifyItemChanged(position)
            onItemClick(notification)
        }
    }

    override fun getItemCount(): Int = notifications.size

    fun updateData(newList: List<Notification>) {
        notifications.clear()
        notifications.addAll(newList)
        notifyDataSetChanged()
    }
}
