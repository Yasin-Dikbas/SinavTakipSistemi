package com.yasin.sinavtakipsistemi

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.datepicker.MaterialDatePicker
import org.json.JSONObject
import java.io.BufferedReader
import java.io.DataOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*

class ScheduleActivity : AppCompatActivity() {

    private val baseUrl = "http://10.0.2.2:3000"
    private val timeoutMs = 180000

    private var currentSessionCount = 3
    private lateinit var container: LinearLayout

    private var formatliBaslangicTarihi: String? = null
    private var formatliBitisTarihi: String? = null

    private val dynamicTimeSlots = mutableListOf<String>()

    private lateinit var spSchedulePeriod: Spinner
    private lateinit var btnGenerateSchedule: Button
    private lateinit var btnSelectDateRange: Button
    private lateinit var tvSessionCount: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_schedule)

        spSchedulePeriod = findViewById(R.id.spSchedulePeriod)
        btnSelectDateRange = findViewById(R.id.btnSelectDateRange)
        val btnMinusSession = findViewById<Button>(R.id.btnMinusSession)
        val btnPlusSession = findViewById<Button>(R.id.btnPlusSession)
        tvSessionCount = findViewById(R.id.tvSessionCount)
        btnGenerateSchedule = findViewById(R.id.btnGenerateSchedule)
        val btnBackupDB = findViewById<Button>(R.id.btnBackupDB)
        val btnBackSchedule = findViewById<ImageButton>(R.id.btnBackSchedule)
        val btnViewSchedule = findViewById<Button>(R.id.btnViewSchedule)

        container = findViewById(R.id.sessionCheckboxContainer)

        val donemler = arrayOf(
            "2025-2026 Bahar Dönemi",
            "2025-2026 Güz Dönemi"
        )

        val periodAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, donemler)
        periodAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spSchedulePeriod.adapter = periodAdapter

        tvSessionCount.text = currentSessionCount.toString()

        fetchOturumlar()

        btnPlusSession.setOnClickListener {
            if (dynamicTimeSlots.isEmpty()) {
                Toast.makeText(this, "Önce oturum bilgileri yüklenmeli.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (currentSessionCount < dynamicTimeSlots.size) {
                currentSessionCount++
                tvSessionCount.text = currentSessionCount.toString()
                updateCheckboxList()
            } else {
                Toast.makeText(
                    this,
                    "Veritabanında maksimum ${dynamicTimeSlots.size} oturum tanımlı.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        btnMinusSession.setOnClickListener {
            if (currentSessionCount > 1) {
                currentSessionCount--
                tvSessionCount.text = currentSessionCount.toString()
                updateCheckboxList()
            }
        }

        btnSelectDateRange.setOnClickListener {
            val dateRangePicker = MaterialDatePicker.Builder.dateRangePicker()
                .setTitleText("Sınav Tarih Aralığını Seçin")
                .build()

            dateRangePicker.show(supportFragmentManager, "DATE_RANGE_PICKER")

            dateRangePicker.addOnPositiveButtonClickListener { selection ->
                val startDate = Date(selection.first)
                val endDate = Date(selection.second)

                val displayFormatter = SimpleDateFormat("dd MMM yyyy", Locale("tr"))
                btnSelectDateRange.text =
                    "${displayFormatter.format(startDate)} - ${displayFormatter.format(endDate)}"

                val dbFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                formatliBaslangicTarihi = dbFormatter.format(startDate)
                formatliBitisTarihi = dbFormatter.format(endDate)
            }
        }

        btnGenerateSchedule.setOnClickListener {
            takvimOlustur()
        }

        btnBackupDB.setOnClickListener {
            veritabaniYedekle()
        }

        btnBackSchedule.setOnClickListener {
            finish()
        }

        btnViewSchedule.setOnClickListener {
            val donemKodu = getSelectedDonemKodu()

            val intent = Intent(this, ViewScheduleActivity::class.java)
            intent.putExtra("donem", donemKodu)
            startActivity(intent)
        }
    }

    private fun takvimOlustur() {
        val baslangic = formatliBaslangicTarihi
        val bitis = formatliBitisTarihi

        if (baslangic == null || bitis == null) {
            Toast.makeText(this, "Lütfen sınav tarih aralığını seçiniz.", Toast.LENGTH_SHORT).show()
            return
        }

        if (dynamicTimeSlots.isEmpty()) {
            Toast.makeText(this, "Oturum bilgileri yüklenemedi.", Toast.LENGTH_SHORT).show()
            return
        }

        val donemKodu = getSelectedDonemKodu()

        btnGenerateSchedule.isEnabled = false
        btnGenerateSchedule.text = "Planlanıyor..."

        Thread {
            var conn: HttpURLConnection? = null

            try {
                val jsonParam = JSONObject().apply {
                    put("donem", donemKodu)
                    put("baslangicTarihi", baslangic)
                    put("bitisTarihi", bitis)
                    put("oturumSayisi", currentSessionCount)
                }

                val url = URL("$baseUrl/api/takvim-olustur")
                conn = url.openConnection() as HttpURLConnection
                conn.connectTimeout = timeoutMs
                conn.readTimeout = timeoutMs
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json;charset=UTF-8")
                conn.doOutput = true

                DataOutputStream(conn.outputStream).use { os ->
                    os.write(jsonParam.toString().toByteArray(Charsets.UTF_8))
                    os.flush()
                }

                val responseCode = conn.responseCode

                if (responseCode == 200) {
                    val message = readMessage(conn.inputStream)
                    runOnUiThread {
                        Toast.makeText(
                            this,
                            message.ifBlank { "$donemKodu dönemi sınav takvimi oluşturuldu." },
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } else {
                    val errorMessage = conn.errorStream?.let { readErrorMessage(it) }
                        ?: "Takvim oluşturulamadı. Hata kodu: $responseCode"

                    runOnUiThread {
                        Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
                    }
                }

            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(
                        this,
                        "Bağlantı hatası: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } finally {
                conn?.disconnect()

                runOnUiThread {
                    btnGenerateSchedule.isEnabled = true
                    btnGenerateSchedule.text = "SINAV TAKVİMİ OLUŞTUR"
                }
            }
        }.start()
    }

    private fun veritabaniYedekle() {
        Toast.makeText(this, "Yedekleme başlatıldı...", Toast.LENGTH_SHORT).show()

        Thread {
            var conn: HttpURLConnection? = null

            try {
                val url = URL("$baseUrl/api/yedekle")
                conn = url.openConnection() as HttpURLConnection
                conn.connectTimeout = timeoutMs
                conn.readTimeout = timeoutMs
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json;charset=UTF-8")
                conn.doOutput = true

                val json = JSONObject().apply {
                    put("klasorYolu", "C:\\Yedekler\\")
                }

                DataOutputStream(conn.outputStream).use { os ->
                    os.write(json.toString().toByteArray(Charsets.UTF_8))
                    os.flush()
                }

                if (conn.responseCode == 200) {
                    val message = readMessage(conn.inputStream)
                    runOnUiThread {
                        Toast.makeText(
                            this,
                            message.ifBlank { "Veritabanı yedeği başarıyla alındı." },
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } else {
                    val errorMessage = conn.errorStream?.let { readErrorMessage(it) }
                        ?: "Yedekleme başarısız."

                    runOnUiThread {
                        Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
                    }
                }

            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(
                        this,
                        "Yedekleme bağlantı hatası: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } finally {
                conn?.disconnect()
            }
        }.start()
    }

    private fun fetchOturumlar() {
        Thread {
            var conn: HttpURLConnection? = null

            try {
                val url = URL("$baseUrl/api/oturumlar")
                conn = url.openConnection() as HttpURLConnection
                conn.connectTimeout = timeoutMs
                conn.readTimeout = timeoutMs
                conn.requestMethod = "GET"

                if (conn.responseCode == 200) {
                    val responseText = BufferedReader(
                        InputStreamReader(conn.inputStream, "UTF-8")
                    ).use { it.readText() }

                    val dataArray = JSONObject(responseText).getJSONArray("data")

                    dynamicTimeSlots.clear()

                    for (i in 0 until dataArray.length()) {
                        val row = dataArray.getJSONObject(i)
                        val id = row.optInt("OturumID", i + 1)
                        val baslangicSaat = row.optString("BaslangicSaat", "00:00").take(5)
                        val bitisSaat = row.optString("BitisSaat", "00:00").take(5)

                        dynamicTimeSlots.add("Oturum $id: $baslangicSaat - $bitisSaat")
                    }

                    runOnUiThread {
                        if (dynamicTimeSlots.isNotEmpty()) {
                            if (currentSessionCount > dynamicTimeSlots.size) {
                                currentSessionCount = dynamicTimeSlots.size
                            }

                            tvSessionCount.text = currentSessionCount.toString()
                            updateCheckboxList()
                        } else {
                            Toast.makeText(this, "DB'de oturum kaydı bulunamadı.", Toast.LENGTH_LONG).show()
                        }
                    }

                } else {
                    runOnUiThread {
                        Toast.makeText(
                            this,
                            "Oturumlar alınamadı. Hata: ${conn.responseCode}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(
                        this,
                        "Oturum bağlantı hatası: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } finally {
                conn?.disconnect()
            }
        }.start()
    }

    private fun updateCheckboxList() {
        container.removeAllViews()

        if (dynamicTimeSlots.isEmpty()) return

        val loopLimit = currentSessionCount.coerceAtMost(dynamicTimeSlots.size)

        for (i in 0 until loopLimit) {
            val cb = CheckBox(this)
            cb.text = dynamicTimeSlots[i]
            cb.setTextColor(ContextCompat.getColor(this, android.R.color.white))
            cb.buttonTintList = ColorStateList.valueOf(Color.WHITE)
            cb.isChecked = true
            cb.isEnabled = false
            cb.setPadding(16, 20, 16, 20)

            container.addView(cb)
        }
    }

    private fun getSelectedDonemKodu(): String {
        val secilenDonemText = spSchedulePeriod.selectedItem?.toString() ?: ""

        return when {
            secilenDonemText.contains("Bahar", ignoreCase = true) -> "Bahar"
            secilenDonemText.contains("Güz", ignoreCase = true) -> "Guz"
            secilenDonemText.contains("Guz", ignoreCase = true) -> "Guz"
            else -> "Bahar"
        }
    }

    private fun readMessage(inputStream: java.io.InputStream): String {
        val text = BufferedReader(InputStreamReader(inputStream, "UTF-8")).use { it.readText() }

        return try {
            JSONObject(text).optString("message", text)
        } catch (e: Exception) {
            text
        }
    }

    private fun readErrorMessage(inputStream: java.io.InputStream): String {
        val text = BufferedReader(InputStreamReader(inputStream, "UTF-8")).use { it.readText() }

        return try {
            val json = JSONObject(text)
            json.optString("error", json.optString("message", "Bilinmeyen hata"))
        } catch (e: Exception) {
            text
        }
    }
}