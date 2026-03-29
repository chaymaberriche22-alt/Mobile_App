package com.example.newapp.adappters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.newapp.R
import com.google.android.material.card.MaterialCardView

class MedicineAdapter(
    private val medicines: MutableList<Medicine>,
    private val showActions: Boolean = true,
    private val onItemClick: (Medicine) -> Unit,
    private val onEditClick: (Medicine) -> Unit,
    private val onDeleteClick: (Medicine) -> Unit
) : RecyclerView.Adapter<MedicineAdapter.MedicineViewHolder>() {

    data class Medicine(
        val id: String,
        val name: String,
        val dosage: String,
        val time: String,
        val status: MedicineStatus,
        val notes: String = ""
    )

    enum class MedicineStatus {
        PENDING, TAKEN, MISSED
    }

    class MedicineViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val cardView: MaterialCardView = itemView.findViewById(R.id.cardView)
        val ivMedicineIcon: ImageView = itemView.findViewById(R.id.ivMedicineIcon)
        val tvMedicineName: TextView = itemView.findViewById(R.id.tvMedicineName)
        val tvMedicineDosage: TextView = itemView.findViewById(R.id.tvMedicineDosage)
        val tvMedicineTime: TextView = itemView.findViewById(R.id.tvMedicineTime)
        val statusIndicator: View = itemView.findViewById(R.id.statusIndicator)
        val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)

        // ACTIONS
        val ivEdit: ImageView = itemView.findViewById(R.id.ivEdit)
        val ivDelete: ImageView = itemView.findViewById(R.id.ivDelete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MedicineViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_medicine_modern, parent, false)
        return MedicineViewHolder(view)
    }

    override fun onBindViewHolder(holder: MedicineViewHolder, position: Int) {
        val medicine = medicines[position]

        holder.tvMedicineName.text = medicine.name
        holder.tvMedicineDosage.text = medicine.dosage
        holder.tvMedicineTime.text = medicine.time

        when (medicine.status) {
            MedicineStatus.PENDING -> {
                holder.statusIndicator.setBackgroundResource(R.drawable.status_pending)
                holder.tvStatus.text = "Pending"
                holder.tvStatus.setTextColor(holder.itemView.context.getColor(R.color.warning))
            }
            MedicineStatus.TAKEN -> {
                holder.statusIndicator.setBackgroundResource(R.drawable.status_taken)
                holder.tvStatus.text = "Taken"
                holder.tvStatus.setTextColor(holder.itemView.context.getColor(R.color.success))
            }
            MedicineStatus.MISSED -> {
                holder.statusIndicator.setBackgroundResource(R.drawable.status_missed)
                holder.tvStatus.text = "Missed"
                holder.tvStatus.setTextColor(holder.itemView.context.getColor(R.color.error))
            }
        }

        // Actions Visibility
        if (showActions) {
            holder.ivEdit.visibility = View.VISIBLE
            holder.ivDelete.visibility = View.VISIBLE
            holder.ivEdit.setOnClickListener { onEditClick(medicine) }
            holder.ivDelete.setOnClickListener { onDeleteClick(medicine) }
        } else {
            holder.ivEdit.visibility = View.GONE
            holder.ivDelete.visibility = View.GONE
        }

        // Clicks
        holder.cardView.setOnClickListener {
            onItemClick(medicine)
        }
    }

    override fun getItemCount(): Int = medicines.size

    fun updateData(newList: List<Medicine>) {
        medicines.clear()
        medicines.addAll(newList)
        notifyDataSetChanged()
    }
}
