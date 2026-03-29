package com.example.newapp.models

import com.example.newapp.adappters.MedicineAdapter

data class Medicine(
    val id: String = "",
    val userId: String = "",
    val name: String = "",
    val dosage: String = "",
    val morningTime: String? = null,
    val afternoonTime: String? = null,
    val eveningTime: String? = null,
    val status: String = "PENDING"
)




