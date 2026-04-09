package com.umran.praktik

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class Mahasiswa(
    val nim: String,
    val nama: String,
    val prodi: String,
    val ipk: Float
)

data class ProdiStats(
    val prodi: String,
    val jumlahMahasiswa: Int,
    val rataIpk: Float,
    val ipkTertinggi: Float
)

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "Kampus.db"
        private const val DATABASE_VERSION = 1
        const val TABLE_MAHASISWA = "mahasiswa"
        const val COL_NIM = "nim"
        const val COL_NAMA = "nama"
        const val COL_PRODI = "prodi"
        const val COL_IPK = "ipk"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createTable = "CREATE TABLE $TABLE_MAHASISWA (" +
                "$COL_NIM TEXT PRIMARY KEY, " +
                "$COL_NAMA TEXT, " +
                "$COL_PRODI TEXT, " +
                "$COL_IPK REAL)"
        db.execSQL(createTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_MAHASISWA")
        onCreate(db)
    }

    // Praktik 1: Membaca data mahasiswa berdasarkan NIM menggunakan Cursor
    fun getMahasiswaByNim(nim: String): Mahasiswa? {
        val db = readableDatabase
        var mahasiswa: Mahasiswa? = null
        var cursor: Cursor? = null

        try {
            // Gunakan parameterized query untuk mencegah SQL injection
            val selection = "$COL_NIM = ?"
            val selectionArgs = arrayOf(nim)

            cursor = db.query(
                TABLE_MAHASISWA,
                null, // columns (null = all)
                selection,
                selectionArgs,
                null,
                null,
                null
            )

            if (cursor != null && cursor.moveToFirst()) {
                mahasiswa = Mahasiswa(
                    nim = cursor.getString(cursor.getColumnIndexOrThrow(COL_NIM)),
                    nama = cursor.getString(cursor.getColumnIndexOrThrow(COL_NAMA)),
                    prodi = cursor.getString(cursor.getColumnIndexOrThrow(COL_PRODI)),
                    ipk = cursor.getFloat(cursor.getColumnIndexOrThrow(COL_IPK))
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            // Inget untuk menutup cursor dan database
            cursor?.close()
            db.close()
        }

        return mahasiswa
    }

    // Praktik 2: Statistik mahasiswa per prodi menggunakan SQL agregasi
    fun getStatistikPerProdi(): List<ProdiStats> {
        val db = readableDatabase
        val listStats = mutableListOf<ProdiStats>()

        // Implementasikan query dengan GROUP BY, COUNT(), AVG(), MAX()
        val query = """
            SELECT $COL_PRODI, 
                   COUNT(*) as jumlah, 
                   AVG($COL_IPK) as rata_ipk, 
                   MAX($COL_IPK) as ipk_max 
            FROM $TABLE_MAHASISWA 
            GROUP BY $COL_PRODI
        """.trimIndent()

        val cursor = db.rawQuery(query, null)

        if (cursor.moveToFirst()) {
            do {
                listStats.add(
                    ProdiStats(
                        prodi = cursor.getString(0),
                        jumlahMahasiswa = cursor.getInt(1),
                        rataIpk = cursor.getFloat(2),
                        ipkTertinggi = cursor.getFloat(3)
                    )
                )
            } while (cursor.moveToNext())
        }
        cursor.close()
        db.close()
        return listStats
    }

    // Praktik 3: Backup database ke file JSON
    fun backupToJson(outputFile: File): Boolean {
        val db = readableDatabase
        val cursor = db.query(TABLE_MAHASISWA, null, null, null, null, null, null)
        val jsonArray = JSONArray()

        try {
            if (cursor.moveToFirst()) {
                do {
                    val obj = JSONObject()
                    obj.put(COL_NIM, cursor.getString(cursor.getColumnIndexOrThrow(COL_NIM)))
                    obj.put(COL_NAMA, cursor.getString(cursor.getColumnIndexOrThrow(COL_NAMA)))
                    obj.put(COL_PRODI, cursor.getString(cursor.getColumnIndexOrThrow(COL_PRODI)))
                    obj.put(COL_IPK, cursor.getFloat(cursor.getColumnIndexOrThrow(COL_IPK)))
                    jsonArray.put(obj)
                } while (cursor.moveToNext())
            }
            // Simpan ke outputFile
            outputFile.writeText(jsonArray.toString(4))
            return true
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        } finally {
            cursor.close()
            db.close()
        }
    }

    // Praktik 3: Restore database dari file JSON
    fun restoreFromJson(inputFile: File): Boolean {
        val db = writableDatabase
        return try {
            // Baca file JSON
            val jsonString = inputFile.readText()
            val jsonArray = JSONArray(jsonString)

            // Gunakan transaction untuk atomicity
            db.beginTransaction()
            try {
                // Clear semua tabel yang ada
                db.delete(TABLE_MAHASISWA, null, null)

                // Insert data dari JSON ke database
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    val values = ContentValues().apply {
                        put(COL_NIM, obj.getString(COL_NIM))
                        put(COL_NAMA, obj.getString(COL_NAMA))
                        put(COL_PRODI, obj.getString(COL_PRODI))
                        put(COL_IPK, obj.getDouble(COL_IPK).toFloat())
                    }
                    db.insert(TABLE_MAHASISWA, null, values)
                }
                db.setTransactionSuccessful()
                true
            } finally {
                db.endTransaction()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        } finally {
            db.close()
        }
    }
}
