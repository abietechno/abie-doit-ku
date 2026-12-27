package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PocketEntity::class,
        CategoryEntity::class,
        FamilyMemberEntity::class,
        TransactionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun pocketDao(): PocketDao
    abstract fun categoryDao(): CategoryDao
    abstract fun memberDao(): FamilyMemberDao
    abstract fun transactionDao(): TransactionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "doit_abie.db"
                ).build().also { INSTANCE = it }
            }

        val defaultPockets = listOf(
            PocketEntity(
                id = "pkt_utama",
                name = "Kantong Utama",
                accountLabel = "DOIT • 0001 2026",
                initialBalance = 0L,
                goalAmount = 0L,
                colorKey = "CYAN",
                iconKey = "WALLET",
                sortOrder = 0
            ),
            PocketEntity(
                id = "pkt_dapur",
                name = "Belanja Dapur",
                accountLabel = "DOIT • 0002 2026",
                initialBalance = 0L,
                goalAmount = 3_000_000L,
                colorKey = "EMERALD",
                iconKey = "CART",
                sortOrder = 1
            ),
            PocketEntity(
                id = "pkt_pendidikan",
                name = "Tabungan Anak",
                accountLabel = "DOIT • 0003 2026",
                initialBalance = 0L,
                goalAmount = 10_000_000L,
                colorKey = "AMBER",
                iconKey = "SCHOOL",
                sortOrder = 2
            ),
            PocketEntity(
                id = "pkt_darurat",
                name = "Dana Darurat",
                accountLabel = "DOIT • 0004 2026",
                initialBalance = 0L,
                goalAmount = 25_000_000L,
                colorKey = "INDIGO",
                iconKey = "SHIELD",
                sortOrder = 3
            )
        )

        val defaultCategories = listOf(
            // Pemasukan
            CategoryEntity("cat_gaji", "Gaji Bulanan", "INCOME", "WORK", "EMERALD"),
            CategoryEntity("cat_usaha", "Usaha Sampingan", "INCOME", "STORE", "CYAN"),
            CategoryEntity("cat_bonus", "Bonus & THR", "INCOME", "GIFT", "AMBER"),
            CategoryEntity("cat_invest", "Dividen / Investasi", "INCOME", "TRENDING", "INDIGO"),
            CategoryEntity("cat_masuk_lain", "Pemasukan Lain", "INCOME", "WALLET", "TEAL"),
            // Pengeluaran
            CategoryEntity("cat_dapur", "Belanja Dapur", "EXPENSE", "CART", "ORANGE"),
            CategoryEntity("cat_makan", "Makan & Jajan", "EXPENSE", "FOOD", "CORAL"),
            CategoryEntity("cat_listrik", "Listrik, Air & Gas", "EXPENSE", "BOLT", "AMBER"),
            CategoryEntity("cat_internet", "Internet & Pulsa", "EXPENSE", "WIFI", "CYAN"),
            CategoryEntity("cat_transport", "Transportasi & BBM", "EXPENSE", "CAR", "INDIGO"),
            CategoryEntity("cat_pendidikan", "Pendidikan Anak", "EXPENSE", "SCHOOL", "PURPLE"),
            CategoryEntity("cat_kesehatan", "Kesehatan", "EXPENSE", "HEALTH", "ROSE"),
            CategoryEntity("cat_cicilan", "Cicilan & Tagihan", "EXPENSE", "BILL", "SLATE"),
            CategoryEntity("cat_hiburan", "Hiburan Keluarga", "EXPENSE", "PLAY", "PINK"),
            CategoryEntity("cat_sedekah", "Sedekah & Zakat", "EXPENSE", "HEART", "EMERALD"),
            CategoryEntity("cat_keluar_lain", "Pengeluaran Lain", "EXPENSE", "TAG", "TEAL")
        )

        val defaultMembers = listOf(
            FamilyMemberEntity("mem_ayah", "Ayah", "Kepala Keluarga"),
            FamilyMemberEntity("mem_ibu", "Ibu", "Bendahara Keluarga")
        )
    }
}
