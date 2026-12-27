package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "pockets")
data class PocketEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val accountLabel: String = "",
    val initialBalance: Long = 0L,
    val goalAmount: Long = 0L,
    val colorKey: String = "CYAN",
    val iconKey: String = "WALLET",
    val sortOrder: Int = 0
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: String, // "INCOME" or "EXPENSE"
    val iconKey: String = "SHOPPING",
    val colorKey: String = "AMBER",
    val monthlyBudget: Long = 0L
)

@Entity(tableName = "family_members")
data class FamilyMemberEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val role: String = "Keluarga"
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val dateIso: String, // YYYY-MM-DD
    val type: String, // "INCOME" or "EXPENSE"
    val amount: Long,
    val categoryId: String,
    val categoryName: String,
    val pocketId: String,
    val pocketName: String,
    val memberName: String,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)
