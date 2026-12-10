package com.example.myapplication.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.myapplication.model.AppointmentItem
import com.example.myapplication.model.GrowthRecord
import com.example.myapplication.model.VaccineItem

class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    data class NationalStatus(
        val isCompleted: Boolean,
        val completedDateMillis: Long?,
        val attachmentPath: String? = null,
        val customNote: String? = null
    )

    companion object {
        private const val DATABASE_NAME = "baby_tracker.db"
        private const val DATABASE_VERSION = 4

        // Feed logs table
        private const val TABLE_FEED = "feed_logs"
        private const val COL_FEED_ID = "id"
        private const val COL_FEED_START = "start_time"
        private const val COL_FEED_END = "end_time"
        private const val COL_FEED_DURATION = "duration_minutes"
        private const val COL_FEED_TYPE = "feed_type"
        private const val COL_FEED_NOTE = "note"

        // Growth records table
        private const val TABLE_GROWTH = "growth_records"
        private const val COL_GROWTH_ID = "id"
        private const val COL_GROWTH_DATE = "date_millis"
        private const val COL_GROWTH_WEIGHT = "weight_kg"
        private const val COL_GROWTH_HEIGHT = "height_cm"
        private const val COL_GROWTH_HEAD = "head_cm"
        private const val COL_GROWTH_NOTES = "notes"

        // Vaccine status table
        private const val TABLE_VACCINE = "vaccine_status"
        private const val COL_VAC_CODE = "code"
        private const val COL_VAC_COMPLETED = "is_completed"
        private const val COL_VAC_COMPLETED_DATE = "completed_date"
        private const val COL_VAC_NOTE = "custom_note"

        // Custom vaccines table
        private const val TABLE_CUSTOM_VAC = "custom_vaccines"
        private const val COL_CVAC_ID = "id"
        private const val COL_CVAC_NAME = "name"
        private const val COL_CVAC_DATE = "target_date"
        private const val COL_CVAC_DESC = "description"
        private const val COL_CVAC_COMPLETED = "is_completed"
        private const val COL_CVAC_COMPLETED_DATE = "completed_date"
        private const val COL_CVAC_REMINDER = "reminder_days"

        // Appointment status table
        private const val TABLE_APP_STATUS = "appointment_status"
        private const val COL_APP_CODE = "code"
        private const val COL_APP_COMPLETED = "is_completed"
        private const val COL_APP_COMPLETED_DATE = "completed_date"
        private const val COL_APP_ATTACHMENT = "attachment_path"
        private const val COL_APP_NOTE = "custom_note"

        // Custom appointments table
        private const val TABLE_CUSTOM_APP = "custom_appointments"
        private const val COL_CAPP_ID = "id"
        private const val COL_CAPP_NAME = "name"
        private const val COL_CAPP_DATE = "target_date"
        private const val COL_CAPP_DESC = "description"
        private const val COL_CAPP_COMPLETED = "is_completed"
        private const val COL_CAPP_COMPLETED_DATE = "completed_date"
        private const val COL_CAPP_ATTACHMENT = "attachment_path"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createFeedTable = """
            CREATE TABLE $TABLE_FEED (
                $COL_FEED_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_FEED_START INTEGER NOT NULL,
                $COL_FEED_END INTEGER NOT NULL,
                $COL_FEED_DURATION INTEGER NOT NULL,
                $COL_FEED_TYPE TEXT NOT NULL,
                $COL_FEED_NOTE TEXT
            )
        """.trimIndent()

        val createGrowthTable = """
            CREATE TABLE $TABLE_GROWTH (
                $COL_GROWTH_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_GROWTH_DATE INTEGER NOT NULL,
                $COL_GROWTH_WEIGHT REAL NOT NULL,
                $COL_GROWTH_HEIGHT REAL NOT NULL,
                $COL_GROWTH_HEAD REAL NOT NULL,
                $COL_GROWTH_NOTES TEXT
            )
        """.trimIndent()

        val createVaccineTable = """
            CREATE TABLE $TABLE_VACCINE (
                $COL_VAC_CODE TEXT PRIMARY KEY,
                $COL_VAC_COMPLETED INTEGER NOT NULL,
                $COL_VAC_COMPLETED_DATE INTEGER,
                $COL_VAC_NOTE TEXT
            )
        """.trimIndent()

        val createCustomVacTable = """
            CREATE TABLE $TABLE_CUSTOM_VAC (
                $COL_CVAC_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_CVAC_NAME TEXT NOT NULL,
                $COL_CVAC_DATE INTEGER NOT NULL,
                $COL_CVAC_DESC TEXT,
                $COL_CVAC_COMPLETED INTEGER NOT NULL DEFAULT 0,
                $COL_CVAC_COMPLETED_DATE INTEGER,
                $COL_CVAC_REMINDER INTEGER NOT NULL DEFAULT 1
            )
        """.trimIndent()

        val createAppStatusTable = """
            CREATE TABLE $TABLE_APP_STATUS (
                $COL_APP_CODE TEXT PRIMARY KEY,
                $COL_APP_COMPLETED INTEGER NOT NULL,
                $COL_APP_COMPLETED_DATE INTEGER,
                $COL_APP_ATTACHMENT TEXT,
                $COL_APP_NOTE TEXT
            )
        """.trimIndent()

        val createCustomAppTable = """
            CREATE TABLE $TABLE_CUSTOM_APP (
                $COL_CAPP_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_CAPP_NAME TEXT NOT NULL,
                $COL_CAPP_DATE INTEGER NOT NULL,
                $COL_CAPP_DESC TEXT,
                $COL_CAPP_COMPLETED INTEGER NOT NULL DEFAULT 0,
                $COL_CAPP_COMPLETED_DATE INTEGER,
                $COL_CAPP_ATTACHMENT TEXT
            )
        """.trimIndent()

        db.execSQL(createFeedTable)
        db.execSQL(createGrowthTable)
        db.execSQL(createVaccineTable)
        db.execSQL(createCustomVacTable)
        db.execSQL(createAppStatusTable)
        db.execSQL(createCustomAppTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            val createCustomVacTable = """
                CREATE TABLE $TABLE_CUSTOM_VAC (
                    $COL_CVAC_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                    $COL_CVAC_NAME TEXT NOT NULL,
                    $COL_CVAC_DATE INTEGER NOT NULL,
                    $COL_CVAC_DESC TEXT,
                    $COL_CVAC_COMPLETED INTEGER NOT NULL DEFAULT 0,
                    $COL_CVAC_COMPLETED_DATE INTEGER,
                    $COL_CVAC_REMINDER INTEGER NOT NULL DEFAULT 1
                )
            """.trimIndent()
            db.execSQL(createCustomVacTable)
        }
        if (oldVersion < 3) {
            val createAppStatusTable = """
                CREATE TABLE $TABLE_APP_STATUS (
                    $COL_APP_CODE TEXT PRIMARY KEY,
                    $COL_APP_COMPLETED INTEGER NOT NULL,
                    $COL_APP_COMPLETED_DATE INTEGER,
                    $COL_APP_ATTACHMENT TEXT,
                    $COL_APP_NOTE TEXT
                )
            """.trimIndent()

            val createCustomAppTable = """
                CREATE TABLE $TABLE_CUSTOM_APP (
                    $COL_CAPP_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                    $COL_CAPP_NAME TEXT NOT NULL,
                    $COL_CAPP_DATE INTEGER NOT NULL,
                    $COL_CAPP_DESC TEXT,
                    $COL_CAPP_COMPLETED INTEGER NOT NULL DEFAULT 0,
                    $COL_CAPP_COMPLETED_DATE INTEGER,
                    $COL_CAPP_ATTACHMENT TEXT
                )
            """.trimIndent()

            db.execSQL(createAppStatusTable)
            db.execSQL(createCustomAppTable)
        }
        if (oldVersion < 4) {
            try {
                db.execSQL("ALTER TABLE $TABLE_VACCINE ADD COLUMN $COL_VAC_NOTE TEXT")
            } catch (e: Exception) { e.printStackTrace() }
            try {
                db.execSQL("ALTER TABLE $TABLE_APP_STATUS ADD COLUMN $COL_APP_NOTE TEXT")
            } catch (e: Exception) { e.printStackTrace() }
        }
    }

    // --- GROWTH RECORD METHODS ---
    fun insertGrowthRecord(record: GrowthRecord): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_GROWTH_DATE, record.dateMillis)
            put(COL_GROWTH_WEIGHT, record.weightKg)
            put(COL_GROWTH_HEIGHT, record.heightCm)
            put(COL_GROWTH_HEAD, record.headCircumferenceCm)
            put(COL_GROWTH_NOTES, record.notes)
        }
        return db.insert(TABLE_GROWTH, null, values)
    }

    fun getAllGrowthRecords(): List<GrowthRecord> {
        val list = mutableListOf<GrowthRecord>()
        val db = readableDatabase
        val cursor = db.query(
            TABLE_GROWTH, null, null, null, null, null, "$COL_GROWTH_DATE DESC"
        )
        cursor.use { c ->
            val idIdx = c.getColumnIndexOrThrow(COL_GROWTH_ID)
            val dateIdx = c.getColumnIndexOrThrow(COL_GROWTH_DATE)
            val weightIdx = c.getColumnIndexOrThrow(COL_GROWTH_WEIGHT)
            val heightIdx = c.getColumnIndexOrThrow(COL_GROWTH_HEIGHT)
            val headIdx = c.getColumnIndexOrThrow(COL_GROWTH_HEAD)
            val noteIdx = c.getColumnIndexOrThrow(COL_GROWTH_NOTES)

            while (c.moveToNext()) {
                list.add(
                    GrowthRecord(
                        id = c.getLong(idIdx),
                        dateMillis = c.getLong(dateIdx),
                        weightKg = c.getDouble(weightIdx),
                        heightCm = c.getDouble(heightIdx),
                        headCircumferenceCm = c.getDouble(headIdx),
                        notes = c.getString(noteIdx) ?: ""
                    )
                )
            }
        }
        return list
    }

    fun deleteGrowthRecord(id: Long): Int {
        val db = writableDatabase
        return db.delete(TABLE_GROWTH, "$COL_GROWTH_ID=?", arrayOf(id.toString()))
    }

    // --- VACCINE STATUS METHODS ---
    fun setVaccineCompleted(code: String, isCompleted: Boolean, dateMillis: Long?) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_VAC_COMPLETED, if (isCompleted) 1 else 0)
            put(COL_VAC_COMPLETED_DATE, dateMillis)
        }
        val rowsUpdated = db.update(TABLE_VACCINE, values, "$COL_VAC_CODE=?", arrayOf(code))
        if (rowsUpdated == 0) {
            values.put(COL_VAC_CODE, code)
            db.insert(TABLE_VACCINE, null, values)
        }
    }

    fun setNationalVaccineDescription(code: String, note: String) {
        val db = writableDatabase
        val updateVal = ContentValues().apply {
            put(COL_VAC_NOTE, note)
        }
        val rowsUpdated = db.update(TABLE_VACCINE, updateVal, "$COL_VAC_CODE=?", arrayOf(code))
        if (rowsUpdated == 0) {
            val insertVal = ContentValues().apply {
                put(COL_VAC_CODE, code)
                put(COL_VAC_COMPLETED, 0)
                put(COL_VAC_NOTE, note)
            }
            db.insert(TABLE_VACCINE, null, insertVal)
        }
    }

    fun getVaccineStatusMap(): Map<String, NationalStatus> {
        val map = mutableMapOf<String, NationalStatus>()
        val db = readableDatabase
        val cursor = db.query(TABLE_VACCINE, null, null, null, null, null, null)
        cursor.use { c ->
            val codeIdx = c.getColumnIndexOrThrow(COL_VAC_CODE)
            val compIdx = c.getColumnIndexOrThrow(COL_VAC_COMPLETED)
            val dateIdx = c.getColumnIndexOrThrow(COL_VAC_COMPLETED_DATE)
            val noteIdx = c.getColumnIndex(COL_VAC_NOTE)

            while (c.moveToNext()) {
                val code = c.getString(codeIdx)
                val isCompleted = c.getInt(compIdx) == 1
                val date = if (c.isNull(dateIdx)) null else c.getLong(dateIdx)
                val note = if (noteIdx != -1 && !c.isNull(noteIdx)) c.getString(noteIdx) else null

                map[code] = NationalStatus(isCompleted, date, null, note)
            }
        }
        return map
    }

    // --- CUSTOM VACCINE METHODS ---
    fun insertCustomVaccine(item: VaccineItem): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_CVAC_NAME, item.name)
            put(COL_CVAC_DATE, item.calculatedDateMillis)
            put(COL_CVAC_DESC, item.description)
            put(COL_CVAC_COMPLETED, if (item.isCompleted) 1 else 0)
            put(COL_CVAC_COMPLETED_DATE, item.completedDateMillis)
            put(COL_CVAC_REMINDER, item.reminderDaysBefore)
        }
        return db.insert(TABLE_CUSTOM_VAC, null, values)
    }

    fun getAllCustomVaccines(): List<VaccineItem> {
        val list = mutableListOf<VaccineItem>()
        val db = readableDatabase
        val cursor = db.query(TABLE_CUSTOM_VAC, null, null, null, null, null, "$COL_CVAC_DATE ASC")
        cursor.use { c ->
            val idIdx = c.getColumnIndexOrThrow(COL_CVAC_ID)
            val nameIdx = c.getColumnIndexOrThrow(COL_CVAC_NAME)
            val dateIdx = c.getColumnIndexOrThrow(COL_CVAC_DATE)
            val descIdx = c.getColumnIndexOrThrow(COL_CVAC_DESC)
            val compIdx = c.getColumnIndexOrThrow(COL_CVAC_COMPLETED)
            val compDateIdx = c.getColumnIndexOrThrow(COL_CVAC_COMPLETED_DATE)
            val remIdx = c.getColumnIndexOrThrow(COL_CVAC_REMINDER)

            while (c.moveToNext()) {
                val id = c.getLong(idIdx)
                list.add(
                    VaccineItem(
                        id = id,
                        code = "CUSTOM_$id",
                        name = c.getString(nameIdx),
                        targetMonth = 0,
                        calculatedDateMillis = c.getLong(dateIdx),
                        isCompleted = c.getInt(compIdx) == 1,
                        completedDateMillis = if (c.isNull(compDateIdx)) null else c.getLong(compDateIdx),
                        description = c.getString(descIdx) ?: "",
                        isCustom = true,
                        reminderDaysBefore = c.getInt(remIdx)
                    )
                )
            }
        }
        return list
    }

    fun setCustomVaccineCompleted(id: Long, isCompleted: Boolean, dateMillis: Long?) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_CVAC_COMPLETED, if (isCompleted) 1 else 0)
            put(COL_CVAC_COMPLETED_DATE, dateMillis)
        }
        db.update(TABLE_CUSTOM_VAC, values, "$COL_CVAC_ID=?", arrayOf(id.toString()))
    }

    fun updateCustomVaccineDescription(id: Long, description: String) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_CVAC_DESC, description)
        }
        db.update(TABLE_CUSTOM_VAC, values, "$COL_CVAC_ID=?", arrayOf(id.toString()))
    }

    fun deleteCustomVaccine(id: Long): Int {
        val db = writableDatabase
        return db.delete(TABLE_CUSTOM_VAC, "$COL_CVAC_ID=?", arrayOf(id.toString()))
    }

    // --- APPOINTMENT METHODS ---
    fun setAppointmentCompleted(code: String, isCompleted: Boolean, dateMillis: Long?, attachmentPath: String?) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_APP_COMPLETED, if (isCompleted) 1 else 0)
            put(COL_APP_COMPLETED_DATE, dateMillis)
            put(COL_APP_ATTACHMENT, attachmentPath)
        }
        val rowsUpdated = db.update(TABLE_APP_STATUS, values, "$COL_APP_CODE=?", arrayOf(code))
        if (rowsUpdated == 0) {
            values.put(COL_APP_CODE, code)
            db.insert(TABLE_APP_STATUS, null, values)
        }
    }

    fun setNationalAppointmentDescription(code: String, note: String) {
        val db = writableDatabase
        val updateVal = ContentValues().apply {
            put(COL_APP_NOTE, note)
        }
        val rowsUpdated = db.update(TABLE_APP_STATUS, updateVal, "$COL_APP_CODE=?", arrayOf(code))
        if (rowsUpdated == 0) {
            val insertVal = ContentValues().apply {
                put(COL_APP_CODE, code)
                put(COL_APP_COMPLETED, 0)
                put(COL_APP_NOTE, note)
            }
            db.insert(TABLE_APP_STATUS, null, insertVal)
        }
    }

    fun getAppointmentStatusMap(): Map<String, NationalStatus> {
        val map = mutableMapOf<String, NationalStatus>()
        val db = readableDatabase
        val cursor = db.query(TABLE_APP_STATUS, null, null, null, null, null, null)
        cursor.use { c ->
            val codeIdx = c.getColumnIndexOrThrow(COL_APP_CODE)
            val compIdx = c.getColumnIndexOrThrow(COL_APP_COMPLETED)
            val dateIdx = c.getColumnIndexOrThrow(COL_APP_COMPLETED_DATE)
            val attachIdx = c.getColumnIndexOrThrow(COL_APP_ATTACHMENT)
            val noteIdx = c.getColumnIndex(COL_APP_NOTE)

            while (c.moveToNext()) {
                val code = c.getString(codeIdx)
                val isCompleted = c.getInt(compIdx) == 1
                val date = if (c.isNull(dateIdx)) null else c.getLong(dateIdx)
                val attach = c.getString(attachIdx)
                val note = if (noteIdx != -1 && !c.isNull(noteIdx)) c.getString(noteIdx) else null

                map[code] = NationalStatus(isCompleted, date, attach, note)
            }
        }
        return map
    }

    fun insertCustomAppointment(item: AppointmentItem): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_CAPP_NAME, item.name)
            put(COL_CAPP_DATE, item.calculatedDateMillis)
            put(COL_CAPP_DESC, item.description)
            put(COL_CAPP_COMPLETED, if (item.isCompleted) 1 else 0)
            put(COL_CAPP_COMPLETED_DATE, item.completedDateMillis)
            put(COL_CAPP_ATTACHMENT, item.attachmentPath)
        }
        return db.insert(TABLE_CUSTOM_APP, null, values)
    }

    fun getAllCustomAppointments(): List<AppointmentItem> {
        val list = mutableListOf<AppointmentItem>()
        val db = readableDatabase
        val cursor = db.query(TABLE_CUSTOM_APP, null, null, null, null, null, "$COL_CAPP_DATE ASC")
        cursor.use { c ->
            val idIdx = c.getColumnIndexOrThrow(COL_CAPP_ID)
            val nameIdx = c.getColumnIndexOrThrow(COL_CAPP_NAME)
            val dateIdx = c.getColumnIndexOrThrow(COL_CAPP_DATE)
            val descIdx = c.getColumnIndexOrThrow(COL_CAPP_DESC)
            val compIdx = c.getColumnIndexOrThrow(COL_CAPP_COMPLETED)
            val compDateIdx = c.getColumnIndexOrThrow(COL_CAPP_COMPLETED_DATE)
            val attachIdx = c.getColumnIndexOrThrow(COL_CAPP_ATTACHMENT)

            while (c.moveToNext()) {
                val id = c.getLong(idIdx)
                list.add(
                    AppointmentItem(
                        id = id,
                        code = "APP_CUSTOM_$id",
                        name = c.getString(nameIdx),
                        targetMonth = 0,
                        calculatedDateMillis = c.getLong(dateIdx),
                        isCompleted = c.getInt(compIdx) == 1,
                        completedDateMillis = if (c.isNull(compDateIdx)) null else c.getLong(compDateIdx),
                        description = c.getString(descIdx) ?: "",
                        isCustom = true,
                        attachmentPath = c.getString(attachIdx)
                    )
                )
            }
        }
        return list
    }

    fun setCustomAppointmentCompleted(id: Long, isCompleted: Boolean, dateMillis: Long?, attachmentPath: String?) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_CAPP_COMPLETED, if (isCompleted) 1 else 0)
            put(COL_CAPP_COMPLETED_DATE, dateMillis)
            put(COL_CAPP_ATTACHMENT, attachmentPath)
        }
        db.update(TABLE_CUSTOM_APP, values, "$COL_CAPP_ID=?", arrayOf(id.toString()))
    }

    fun updateCustomAppointmentDescription(id: Long, description: String) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_CAPP_DESC, description)
        }
        db.update(TABLE_CUSTOM_APP, values, "$COL_CAPP_ID=?", arrayOf(id.toString()))
    }

    fun deleteCustomAppointment(id: Long): Int {
        val db = writableDatabase
        return db.delete(TABLE_CUSTOM_APP, "$COL_CAPP_ID=?", arrayOf(id.toString()))
    }
}
