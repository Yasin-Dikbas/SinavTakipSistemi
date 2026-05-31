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
import java.io.DataOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale

class AdminMazeretActivity : AppCompatActivity() {

    private lateinit var container: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_mazeret)

        container = findViewById(R.id.mazeretListContainer)
        val btnBackAdminMazeret = findViewById<ImageButton>(R.id.btnBackAdminMazeret)

        btnBackAdminMazeret.setOnClickListener { finish() }

        // Sayfa açılır açılmaz bekleyen mazeretleri getir
        fetchPendingMazeretler()
    }

    private fun fetchPendingMazeretler() {
        container.removeAllViews()

        Thread {
            try {
                val apiUrl = "http://10.0.2.2:3000/api/mazeret-listesi"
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
                                val mazeretId = row.optInt("Mazeret_ID", -1)
                                val adSoyad = "${row.optString("Unvan", "")} ${row.optString("Ad", "")} ${row.optString("Soyad", "")}"
                                val baslangic = formatTarih(row.optString("Baslangic_Tarihi", ""))
                                val bitis = formatTarih(row.optString("Bitis_Tarihi", ""))
                                val aciklama = row.optString("Aciklama", "Açıklama yok")
                                val belgeYolu = row.optString("Belge_Yolu", "Yok")

                                createMazeretCard(mazeretId, adSoyad, baslangic, bitis, aciklama, belgeYolu)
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
                    Toast.makeText(this@AdminMazeretActivity, "Bağlantı Hatası!", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    private fun createMazeretCard(id: Int, adSoyad: String, baslangic: String, bitis: String, aciklama: String, belgeYolu: String) {
        val card = CardView(this)
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, 0, 0, 24)
        card.layoutParams = params
        card.radius = 24f
        card.setCardBackgroundColor(Color.parseColor("#15191C")) // Admin teması koyu gri
        card.cardElevation = 0f

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(30, 30, 30, 30)

        // Hoca Adı
        val tvAdSoyad = TextView(this)
        tvAdSoyad.text = "👤 $adSoyad"
        tvAdSoyad.setTextColor(Color.WHITE)
        tvAdSoyad.textSize = 16f
        tvAdSoyad.setTypeface(null, Typeface.BOLD)
        layout.addView(tvAdSoyad)

        // Tarih ve Belge Bilgisi
        val tvDetay = TextView(this)
        tvDetay.text = "📅 Tarih: $baslangic - $bitis\n📎 Belge: $belgeYolu"
        tvDetay.setTextColor(Color.parseColor("#90A4AE"))
        tvDetay.textSize = 13f
        tvDetay.setPadding(0, 10, 0, 10)
        layout.addView(tvDetay)

        // Açıklama Metni
        val tvAciklama = TextView(this)
        tvAciklama.text = "Açıklama: $aciklama"
        tvAciklama.setTextColor(Color.parseColor("#CFD8DC"))
        tvAciklama.textSize = 14f
        tvAciklama.setPadding(0, 0, 0, 24)
        layout.addView(tvAciklama)

        // Butonlar için yatay düzen (Onayla / Reddet)
        val btnLayout = LinearLayout(this)
        btnLayout.orientation = LinearLayout.HORIZONTAL
        btnLayout.weightSum = 2f

        // REDDET BUTONU
        val btnReddet = Button(this)
        val btnReddetParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        btnReddetParams.setMargins(0, 0, 10, 0)
        btnReddet.layoutParams = btnReddetParams
        btnReddet.text = "REDDET"
        btnReddet.setTextColor(Color.WHITE)
        btnReddet.setBackgroundColor(Color.parseColor("#E53935")) // Kırmızı
        btnReddet.setOnClickListener {
            updateMazeretStatus(id, 2) // 2: Red
        }
        btnLayout.addView(btnReddet)

        // ONAYLA BUTONU
        val btnOnayla = Button(this)
        val btnOnaylaParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        btnOnaylaParams.setMargins(10, 0, 0, 0)
        btnOnayla.layoutParams = btnOnaylaParams
        btnOnayla.text = "ONAYLA"
        btnOnayla.setTextColor(Color.WHITE)
        btnOnayla.setBackgroundColor(Color.parseColor("#43A047")) // Yeşil
        btnOnayla.setOnClickListener {
            updateMazeretStatus(id, 1) // 1: Onay
        }
        btnLayout.addView(btnOnayla)

        layout.addView(btnLayout)
        card.addView(layout)
        container.addView(card)
    }

    private fun updateMazeretStatus(mazeretId: Int, yeniDurum: Int) {
        Thread {
            try {
                val apiUrl = "http://10.0.2.2:3000/api/mazeret-cevapla"
                val jsonParam = JSONObject()
                jsonParam.put("mazeretId", mazeretId)
                jsonParam.put("yeniDurum", yeniDurum)

                val url = URL(apiUrl)
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json;charset=UTF-8")
                conn.setRequestProperty("Accept", "application/json")
                conn.doOutput = true

                val os = DataOutputStream(conn.outputStream)
                os.write(jsonParam.toString().toByteArray(Charsets.UTF_8))
                os.flush()
                os.close()

                if (conn.responseCode == 200) {
                    runOnUiThread {
                        val durumMesaji = if (yeniDurum == 1) "Onaylandı" else "Reddedildi"
                        Toast.makeText(this@AdminMazeretActivity, "Mazeret Talebi $durumMesaji", Toast.LENGTH_SHORT).show()
                        // Listeyi tazele
                        fetchPendingMazeretler()
                    }
                }
                conn.disconnect()
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this@AdminMazeretActivity, "Güncelleme Hatası!", Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }

    private fun showEmptyMessage() {
        val tvEmpty = TextView(this)
        tvEmpty.text = "Sistemde bekleyen mazeret talebi bulunmamaktadır. 🎉"
        tvEmpty.setTextColor(Color.parseColor("#4CAF50"))
        tvEmpty.textSize = 15f
        tvEmpty.gravity = Gravity.CENTER
        tvEmpty.setPadding(0, 40, 0, 0)
        container.addView(tvEmpty)
    }

    // API'den gelen karmaşık tarihi Android'de şık göstermek için ufak yardımcı fonksiyon
    private fun formatTarih(rawDate: String): String {
        return try {
            val dbFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.getDefault())
            val date = dbFormat.parse(rawDate)
            val uiFormat = SimpleDateFormat("dd MMM yyyy", Locale("tr"))
            if (date != null) uiFormat.format(date) else rawDate
        } catch (e: Exception) {
            rawDate // Çeviremezse olduğu gibi bassın
        }
    }
}