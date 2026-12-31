package com.itamadersomajinc.pharmapos.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProductEntity::class,
        BatchEntity::class,
        SaleEntity::class,
        ExpenseEntity::class,
        SupplierBillEntity::class,
        CustomerDueEntity::class,
        CashierClosingEntity::class,
        UserEntity::class,
        SmsLogEntity::class,
        BackupHistoryEntity::class,
        CrdtLogEntity::class,
        SettingEntity::class,
        MetaEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class PharmaPosDatabase : RoomDatabase() {
    abstract fun dao(): PharmaDao

    companion object {
        const val DB_NAME = "pharmapos_room.db"

        fun build(context: Context): PharmaPosDatabase =
            Room.databaseBuilder(context.applicationContext, PharmaPosDatabase::class.java, DB_NAME)
                .fallbackToDestructiveMigration()
                .build()
    }
}
