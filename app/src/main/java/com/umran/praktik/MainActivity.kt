package com.umran.praktik

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var etNim: EditText
    private lateinit var btnCari: Button
    private lateinit var btnStats: Button
    private lateinit var btnBackup: Button
    private lateinit var btnRestore: Button
    private lateinit var tvResult: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        dbHelper = DatabaseHelper(this)

        etNim = findViewById(R.id.etNim)
        btnCari = findViewById(R.id.btnCari)
        btnStats = findViewById(R.id.btnStats)
        btnBackup = findViewById(R.id.btnBackup)
        btnRestore = findViewById(R.id.btnRestore)
        tvResult = findViewById(R.id.tvResult)

        // Tambahkan data dummy saat pertama kali jalankan biar ada isinya
        seedData()

        btnCari.setOnClickListener {
            val nim = etNim.text.toString()
            if (nim.isNotEmpty()) {
                val mhs = dbHelper.getMahasiswaByNim(nim)
                if (mhs != null) {
                    tvResult.text = "Hasil Cari (Praktik 1):\nNama: ${mhs.nama}\nProdi: ${mhs.prodi}\nIPK: ${mhs.ipk}"
                } else {
                    tvResult.text = "Mahasiswa dengan NIM $nim tidak ditemukan"
                }
            } else {
                Toast.makeText(this, "Isi NIM dulu!", Toast.LENGTH_SHORT).show()
            }
        }

        btnStats.setOnClickListener {
            val stats = dbHelper.getStatistikPerProdi()
            if (stats.isNotEmpty()) {
                val sb = StringBuilder("Statistik (Praktik 2):\n")
                stats.forEach {
                    sb.append("\nProdi: ${it.prodi}\nTotal: ${it.jumlahMahasiswa}\nAvg IPK: ${it.rataIpk}\nMax IPK: ${it.ipkTertinggi}\n")
                }
                tvResult.text = sb.toString()
            } else {
                tvResult.text = "Data kosong"
            }
        }

        val backupFile = File(getExternalFilesDir(null), "backup_mahasiswa.json")

        btnBackup.setOnClickListener {
            val success = dbHelper.backupToJson(backupFile)
            if (success) {
                Toast.makeText(this, "Backup berhasil ke: ${backupFile.name}", Toast.LENGTH_LONG).show()
                tvResult.text = "File backup tersimpan di:\n${backupFile.absolutePath}"
            } else {
                Toast.makeText(this, "Backup Gagal", Toast.LENGTH_SHORT).show()
            }
        }

        btnRestore.setOnClickListener {
            if (backupFile.exists()) {
                val success = dbHelper.restoreFromJson(backupFile)
                if (success) {
                    Toast.makeText(this, "Restore Berhasil", Toast.LENGTH_SHORT).show()
                    tvResult.text = "Data berhasil direstore dari JSON"
                } else {
                    Toast.makeText(this, "Restore Gagal", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "File backup tidak ditemukan!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun seedData() {
        // Cek jika data kosong, isi data awal
        val db = dbHelper.writableDatabase
        val cursor = db.rawQuery("SELECT COUNT(*) FROM ${DatabaseHelper.TABLE_MAHASISWA}", null)
        cursor.moveToFirst()
        val count = cursor.getInt(0)
        cursor.close()

        if (count == 0) {
            val dummyData = listOf(
                arrayOf("101", "Budi Santoso", "Informatika", "3.8"),
                arrayOf("102", "Siti Aminah", "Sistem Informasi", "3.9"),
                arrayOf("103", "Andi Wijaya", "Informatika", "3.5"),
                arrayOf("104", "Lia Pratama", "Teknik Elektro", "3.7")
            )
            
            db.beginTransaction()
            try {
                dummyData.forEach {
                    db.execSQL("INSERT INTO ${DatabaseHelper.TABLE_MAHASISWA} VALUES ('${it[0]}', '${it[1]}', '${it[2]}', ${it[3]})")
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }
}
