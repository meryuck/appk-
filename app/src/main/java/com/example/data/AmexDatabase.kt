package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.domain.LabelLayoutConfig
import com.example.domain.LabelType
import com.example.domain.LayoutSerializer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        EquipmentEntity::class,
        LabelTemplateEntity::class,
        LabelHistoryEntity::class,
        CompanySettingsEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AmexDatabase : RoomDatabase() {
    abstract fun equipmentDao(): EquipmentDao
    abstract fun templateDao(): LabelTemplateDao
    abstract fun historyDao(): LabelHistoryDao
    abstract fun settingsDao(): CompanySettingsDao

    companion object {
        const val DB_NAME = "amex_label_manager_independent.db"

        @Volatile
        private var INSTANCE: AmexDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE company_settings ADD COLUMN website TEXT NOT NULL DEFAULT 'amex-engineering.com'")
                db.execSQL("UPDATE company_settings SET phone = '07 84 77 20 21' WHERE phone = ''")
                val calLayout = LabelLayoutConfig.defaultFor(LabelType.CALIBRATION, 55f, 25f)
                val qualLayout = LabelLayoutConfig.defaultFor(LabelType.QUALIFICATION, 55f, 25f)
                val calJson = LayoutSerializer.toJson(calLayout).replace("'", "''")
                val qualJson = LayoutSerializer.toJson(qualLayout).replace("'", "''")
                db.execSQL(
                    "UPDATE label_templates SET widthMm = 55.0, heightMm = 25.0, layoutJson = '$calJson' WHERE isDefault = 1 AND type = 'CALIBRATION'"
                )
                db.execSQL(
                    "UPDATE label_templates SET widthMm = 55.0, heightMm = 25.0, layoutJson = '$qualJson' WHERE isDefault = 1 AND type = 'QUALIFICATION'"
                )
            }
        }

        val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2)

        fun defaultTemplates(): List<LabelTemplateEntity> {
            val calLayout = LabelLayoutConfig.defaultFor(LabelType.CALIBRATION, widthMm = 55f, heightMm = 25f)
            val qualLayout = LabelLayoutConfig.defaultFor(LabelType.QUALIFICATION, widthMm = 55f, heightMm = 25f)
            return listOf(
                LabelTemplateEntity(
                    name = "Étalonnage AMEX",
                    type = LabelType.CALIBRATION.name,
                    widthMm = calLayout.widthMm,
                    heightMm = calLayout.heightMm,
                    layoutJson = LayoutSerializer.toJson(calLayout),
                    isDefault = true
                ),
                LabelTemplateEntity(
                    name = "Qualification AMEX",
                    type = LabelType.QUALIFICATION.name,
                    widthMm = qualLayout.widthMm,
                    heightMm = qualLayout.heightMm,
                    layoutJson = LayoutSerializer.toJson(qualLayout),
                    isDefault = true
                )
            )
        }

        fun getInstance(context: Context): AmexDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AmexDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(*ALL_MIGRATIONS)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                val instance = INSTANCE ?: return@launch
                                instance.settingsDao().save(CompanySettingsEntity())
                                instance.templateDao().insertAll(defaultTemplates())
                            }
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
