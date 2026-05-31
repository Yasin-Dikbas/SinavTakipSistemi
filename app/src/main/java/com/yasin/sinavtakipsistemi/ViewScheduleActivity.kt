package com.yasin.sinavtakipsistemi

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import org.json.JSONObject
import java.io.BufferedReader
import java.io.DataOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale

class ViewScheduleActivity : AppCompatActivity() {

    private val baseUrl = "http://10.0.2.2:3000"
    private val timeoutMs = 120000

    private lateinit var container: LinearLayout
    private lateinit var spFilterBolum: Spinner
    private lateinit var spFilterSinif: Spinner

    private var aktifDonem: String = "Bahar"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_view_schedule)

        aktifDonem = intent.getStringExtra("donem") ?: "Bahar"

        spFilterBolum = findViewById(R.id.spFilterBolum)
        spFilterSinif = findViewById(R.id.spFilterSinif)
        val btnBackViewSchedule = findViewById<ImageButton>(R.id.btnBackViewSchedule)
        container = findViewById(R.id.scheduleResultContainer)

        val bolumler = arrayOf(
            "Yazılım Mühendisliği",
            "Makine Mühendisliği",
            "Elektrik Mühendisliği",
            "Mekatronik Mühendisliği",
            "Enerji Sistemleri Mühendisliği"
        )

        val bolumAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, bolumler)
        bolumAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spFilterBolum.adapter = bolumAdapter

        val siniflar = arrayOf(
            "1. Sınıf",
            "2. Sınıf",
            "3. Sınıf",
            "4. Sınıf"
        )

        val sinifAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, siniflar)
        sinifAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spFilterSinif.adapter = sinifAdapter

        val filterListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                fetchFilteredSchedule(
                    bolum = spFilterBolum.selectedItem.toString(),
                    sinifText = spFilterSinif.selectedItem.toString()
                )
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        spFilterBolum.onItemSelectedListener = filterListener
        spFilterSinif.onItemSelectedListener = filterListener

        btnBackViewSchedule.setOnClickListener {
            finish()
        }
    }

    private fun fetchFilteredSchedule(bolum: String, sinifText: String) {
        showLoadingMessage()

        Thread {
            var conn: HttpURLConnection? = null

            try {
                val sinifNo = sinifText.substringBefore(".").trim().toIntOrNull() ?: 1
                val yariyil = sinifiYariyilaCevir(sinifNo, aktifDonem)

                val json = JSONObject().apply {
                    put("bolumAdi", bolum)
                    put("yariyil", yariyil)
                }

                val url = URL("$baseUrl/api/takvim-filtrele")
                conn = url.openConnection() as HttpURLConnection
                conn.connectTimeout = timeoutMs
                conn.readTimeout = timeoutMs
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json;charset=UTF-8")
                conn.doOutput = true

                DataOutputStream(conn.outputStream).use { os ->
                    os.write(json.toString().toByteArray(Charsets.UTF_8))
                    os.flush()
                }

                if (conn.responseCode == 200) {
                    val responseText = BufferedReader(
                        InputStreamReader(conn.inputStream, "UTF-8")
                    ).use { it.readText() }

                    val jsonResponse = JSONObject(responseText)
                    val dataArray = jsonResponse.optJSONArray("data")

                    runOnUiThread {
                        container.removeAllViews()

                        if (dataArray == null || dataArray.length() == 0) {
                            showEmptyMessage(bolum, sinifText, yariyil)
                            return@runOnUiThread
                        }

                        for (i in 0 until dataArray.length()) {
                            val row = dataArray.getJSONObject(i)

                            renderCard(
                                ders = row.optString("DersAdi", "Bilinmiyor"),
                                tarih = formatTarih(row.optString("Tarih", "")),
                                saat = row.optString("Saat", row.optString("SaatAraligi", "Bilinmiyor")),
                                salon = row.optString("SalonAdi", row.optString("SalonNo", "Atanmadı")),
                                gozetmen = row.optString("GozetmenAdSoyad", "Atanmadı")
                            )
                        }
                    }

                } else {
                    val errorMessage = conn.errorStream?.let { readErrorMessage(it) }
                        ?: "Takvim getirilemedi."

                    runOnUiThread {
                        showErrorMessage(errorMessage)
                    }
                }

            } catch (e: Exception) {
                runOnUiThread {
                    showErrorMessage("Bağlantı hatası: ${e.message}")
                }
            } finally {
                conn?.disconnect()
            }
        }.start()
    }

    private fun sinifiYariyilaCevir(sinifNo: Int, donem: String): Int {
        return if (donem.equals("Bahar", ignoreCase = true)) {
            sinifNo * 2
        } else {
            sinifNo * 2 - 1
        }
    }

    private fun renderCard(
        ders: String,
        tarih: String,
        saat: String,
        salon: String,
        gozetmen: String
    ) {
        val card = CardView(this)

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        params.setMargins(0, 0, 0, 16)
        card.layoutParams = params
        card.radius = 30f
        card.setCardBackgroundColor(Color.parseColor("#15191C"))
        card.cardElevation = 0f

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(30, 30, 30, 30)

        val tvDers = TextView(this)
        tvDers.text = ders
        tvDers.setTextColor(Color.WHITE)
        tvDers.textSize = 17f
        tvDers.setTypeface(null, Typeface.BOLD)
        layout.addView(tvDers)

        val tvDetay = TextView(this)
        tvDetay.text = "📅 Tarih: $tarih\n⏰ Saat: $saat\n🏛️ Salon: $salon\n👤 Gözetmen: $gozetmen"
        tvDetay.setTextColor(Color.parseColor("#90A4AE"))
        tvDetay.textSize = 14f
        tvDetay.setPadding(0, 15, 0, 0)
        layout.addView(tvDetay)

        card.addView(layout)
        container.addView(card)
    }

    private fun showLoadingMessage() {
        runOnUiThread {
            container.removeAllViews()

            val tvLoading = TextView(this)
            tvLoading.text = "Sınav takvimi yükleniyor..."
            tvLoading.setTextColor(Color.parseColor("#90A4AE"))
            tvLoading.textSize = 15f
            tvLoading.gravity = Gravity.CENTER
            tvLoading.setPadding(0, 40, 0, 0)

            container.addView(tvLoading)
        }
    }

    private fun showEmptyMessage(bolum: String, sinifText: String, yariyil: Int) {
        container.removeAllViews()

        val tvEmpty = TextView(this)
        tvEmpty.text = "$bolum - $sinifText için sınav kaydı bulunamadı.\nAktif dönem: $aktifDonem | Aranan yarıyıl: $yariyil"
        tvEmpty.setTextColor(Color.parseColor("#FF3D47"))
        tvEmpty.textSize = 15f
        tvEmpty.gravity = Gravity.CENTER
        tvEmpty.setPadding(0, 40, 0, 0)

        container.addView(tvEmpty)
    }

    private fun showErrorMessage(message: String) {
        container.removeAllViews()

        val tvError = TextView(this)
        tvError.text = message
        tvError.setTextColor(Color.parseColor("#FF3D47"))
        tvError.textSize = 15f
        tvError.gravity = Gravity.CENTER
        tvError.setPadding(0, 40, 0, 0)

        container.addView(tvError)
    }

    private fun formatTarih(hamTarih: String): String {
        if (hamTarih.isBlank()) return "Bilinmiyor"

        val temizTarih = hamTarih.take(10)

        val formatlar = listOf(
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()),
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.getDefault()),
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
        )

        for (format in formatlar) {
            try {
                val date = format.parse(temizTarih)
                if (date != null) {
                    val trFormat = SimpleDateFormat("dd MMMM yyyy, EEEE", Locale("tr"))
                    return trFormat.format(date)
                }
            } catch (_: Exception) {
            }
        }

        return temizTarih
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