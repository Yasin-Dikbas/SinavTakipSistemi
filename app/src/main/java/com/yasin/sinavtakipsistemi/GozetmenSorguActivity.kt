package com.yasin.sinavtakipsistemi

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class GozetmenSorguActivity : AppCompatActivity() {

    private lateinit var container: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_gozetmen_sorgu)

        val etGozetmenSorguAd = findViewById<EditText>(R.id.etGozetmenSorguAd)
        val btnSorgula = findViewById<Button>(R.id.btnSorgula)
        val btnBackSorgu = findViewById<ImageButton>(R.id.btnBackSorgu)
        container = findViewById(R.id.sorguResultContainer)

        // 1. SORGULA BUTONU TETİKLEMESİ (NODE.JS API'YE BAĞLANIYOR)
        btnSorgula.setOnClickListener {
            val arananHoca = etGozetmenSorguAd.text.toString().trim()

            if (arananHoca.isEmpty()) {
                Toast.makeText(this, "Lütfen adınızı veya unvanınızı giriniz.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Arama bitene kadar butonu dondur, ekranı temizle
            btnSorgula.isEnabled = false
            btnSorgula.text = "Sistemde Aranıyor..."
            container.removeAllViews()

            fetchGozetmenSchedules(arananHoca, btnSorgula)
        }

        // 2. GERİ OK BUTONU
        btnBackSorgu.setOnClickListener {
            finish()
        }
    }

    // Arka planda Node.js'e gidip isme göre sınav getiren köprü
    private fun fetchGozetmenSchedules(hocaAdi: String, btnSorgula: Button) {
        Thread {
            try {
                // İsmi URL formatına uygun hale getiriyoruz (Boşlukları %20 yapar)
                val encodedName = URLEncoder.encode(hocaAdi, "UTF-8")

                // Emülatör API adresi (İsme göre arama endpointi)
                val apiUrl = "http://10.0.2.2:3000/api/sinav-takvimi-ad?ad=$encodedName"

                val url = URL(apiUrl)
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "GET"
                conn.setRequestProperty("Accept", "application/json")

                if (conn.responseCode == 200) {
                    val reader = BufferedReader(InputStreamReader(conn.inputStream))
                    val response = reader.readText()
                    reader.close()

                    val jsonObject = JSONObject(response)
                    val dataArray = jsonObject.getJSONArray("data")

                    runOnUiThread {
                        if (dataArray.length() > 0) {
                            for (i in 0 until dataArray.length()) {
                                val row = dataArray.getJSONObject(i)

                                // View'dan dönen verileri çekiyoruz (Veritabanındaki kolon isimleriyle aynı olmalı)
                                val dersAdi = row.optString("DersAdi", "Belirtilmedi")
                                val tarih = row.optString("Tarih", "Belirtilmedi")
                                val oturum = row.optString("Oturum", "Belirtilmedi")
                                val salon = row.optString("SalonAdi", "Bilinmiyor")
                                val kat = row.optString("Kat", "-")

                                createCard(dersAdi, tarih, oturum, salon, kat)
                            }
                        } else {
                            showEmptyMessage()
                        }
                    }
                } else {
                    runOnUiThread { showEmptyMessage() }
                }
                conn.disconnect()
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this@GozetmenSorguActivity, "Bağlantı Hatası: ${e.message}", Toast.LENGTH_LONG).show()
                }
            } finally {
                // İşlem bitince butonu eski haline getiriyoruz
                runOnUiThread {
                    btnSorgula.isEnabled = true
                    btnSorgula.text = "Sınav Görevlerimi Sorgula 🔍"
                }
            }
        }.start()
    }

    // Orijinal tasarımındaki lüks zümrüt kartları dinamik üreten fonksiyon
    private fun createCard(dersAdi: String, tarih: String, oturum: String, salon: String, kat: String) {
        val card = CardView(this)
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, 0, 0, 16)
        card.layoutParams = params
        card.radius = 30f
        card.setCardBackgroundColor(Color.parseColor("#111814"))
        card.cardElevation = 0f

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(24, 24, 24, 24)

        val tvDers = TextView(this)
        tvDers.text = dersAdi
        tvDers.setTextColor(Color.WHITE)
        tvDers.textSize = 16f
        tvDers.setTypeface(null, Typeface.BOLD)
        layout.addView(tvDers)

        val tvDetay = TextView(this)
        tvDetay.text = "📅 Tarih: $tarih   |   ⏰ $oturum\n🏛️ Salon: $salon   |   📍 Konum: $kat"
        tvDetay.setTextColor(Color.parseColor("#7F8C8D"))
        tvDetay.textSize = 13f
        tvDetay.setPadding(0, 12, 0, 0)
        layout.addView(tvDetay)

        card.addView(layout)
        container.addView(card)
    }

    // Görev bulunamadığında basılacak kırmızı mesaj
    private fun showEmptyMessage() {
        val tvEmpty = TextView(this)
        tvEmpty.text = "Girdiğiniz isme ait güncel bir sınav görevi bulunamadı."
        tvEmpty.setTextColor(Color.parseColor("#E74C3C"))
        tvEmpty.textSize = 14f
        tvEmpty.gravity = Gravity.CENTER
        tvEmpty.setPadding(0, 40, 0, 0)
        container.addView(tvEmpty)
    }
}