package com.yasin.sinavtakipsistemi

import android.graphics.Color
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

class SalonIslemleriActivity : AppCompatActivity() {

    private lateinit var listContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_salon_islemleri)

        val etSalonNo = findViewById<EditText>(R.id.etSalonNo)
        val etSalonTip = findViewById<EditText>(R.id.etSalonTip)
        val etSalonKontenjan = findViewById<EditText>(R.id.etSalonKontenjan)
        val etSalonKat = findViewById<EditText>(R.id.etSalonKat)
        val btnSalonKaydet = findViewById<Button>(R.id.btnSalonKaydet)
        val btnBackSalon = findViewById<ImageButton>(R.id.btnBackSalon)

        listContainer = findViewById(R.id.dynamicSalonListContainer)
        btnBackSalon.setOnClickListener { finish() }

        fetchSalonlar()

        btnSalonKaydet.setOnClickListener {
            val no = etSalonNo.text.toString().trim()
            val tip = etSalonTip.text.toString().trim()
            val kontenjanStr = etSalonKontenjan.text.toString().trim()
            val katStr = etSalonKat.text.toString().trim()

            if (no.isEmpty() || tip.isEmpty() || kontenjanStr.isEmpty() || katStr.isEmpty()) {
                Toast.makeText(this, "Tüm alanları doldurunuz.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Güvenli sayı dönüştürme (Uygulamanın çökmesini engeller)
            val kapasiteInt = kontenjanStr.toIntOrNull()
            val katInt = katStr.toIntOrNull()

            if (kapasiteInt == null || katInt == null) {
                Toast.makeText(this, "Kapasite ve Kat sayısal değer olmalıdır!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnSalonKaydet.isEnabled = false
            btnSalonKaydet.text = "İşleniyor..."

            Thread {
                try {
                    val url = URL("http://10.0.2.2:3000/api/salon-ekle")
                    val conn = url.openConnection() as HttpURLConnection
                    conn.requestMethod = "POST"
                    // Türkçe karakterler için UTF-8 eklendi
                    conn.setRequestProperty("Content-Type", "application/json;charset=UTF-8")
                    conn.setRequestProperty("Accept", "application/json")
                    conn.doOutput = true

                    val json = JSONObject()
                    json.put("salonAdi", no)
                    json.put("tip", tip)
                    json.put("kapasite", kapasiteInt)
                    json.put("kat", katInt)

                    // Veriyi UTF-8 formatında gönderiyoruz
                    val os = DataOutputStream(conn.outputStream)
                    os.write(json.toString().toByteArray(Charsets.UTF_8))
                    os.flush()
                    os.close()

                    val responseCode = conn.responseCode
                    if (responseCode in 200..201) {
                        runOnUiThread {
                            Toast.makeText(this@SalonIslemleriActivity, "Salon Eklendi!", Toast.LENGTH_SHORT).show()
                            etSalonNo.text.clear()
                            etSalonTip.text.clear()
                            etSalonKontenjan.text.clear()
                            etSalonKat.text.clear()
                            fetchSalonlar()
                        }
                    } else {
                        // Eğer sunucuda bir hata olursa ekrana yansıtacak
                        runOnUiThread {
                            Toast.makeText(this@SalonIslemleriActivity, "Sunucu Hatası: $responseCode", Toast.LENGTH_LONG).show()
                        }
                    }
                    conn.disconnect()
                } catch (e: Exception) {
                    // İnternet veya bağlantı koparsa ekrana yansıtacak
                    runOnUiThread {
                        Toast.makeText(this@SalonIslemleriActivity, "Bağlantı Hatası: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                } finally {
                    runOnUiThread {
                        btnSalonKaydet.isEnabled = true
                        btnSalonKaydet.text = "Salon Bilgilerini Kaydet"
                    }
                }
            }.start()
        }
    }

    private fun fetchSalonlar() {
        Thread {
            try {
                val url = URL("http://10.0.2.2:3000/api/salonlar")
                val conn = url.openConnection() as HttpURLConnection
                if (conn.responseCode == 200) {
                    val reader = BufferedReader(InputStreamReader(conn.inputStream, "UTF-8"))
                    val dataArray = JSONObject(reader.readText()).getJSONArray("data")
                    runOnUiThread {
                        listContainer.removeAllViews()
                        for (i in 0 until dataArray.length()) {
                            val row = dataArray.getJSONObject(i)
                            createSalonCard(
                                row.optInt("DerslikID", -1),
                                row.optString("SalonNo", "Bilinmiyor"),
                                row.optString("Tip", "Genel"),
                                row.optInt("Kapasite", 0),
                                row.optInt("KatNo", 0)
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }.start()
    }

    private fun createSalonCard(id: Int, no: String, tip: String, kap: Int, kat: Int) {
        val card = CardView(this)
        val params = LinearLayout.LayoutParams(-1, -2)
        params.setMargins(0, 0, 0, 16)
        card.layoutParams = params
        card.radius = 20f
        card.setCardBackgroundColor(Color.parseColor("#2A1A35"))

        val rowLayout = LinearLayout(this)
        rowLayout.orientation = LinearLayout.HORIZONTAL
        rowLayout.gravity = Gravity.CENTER_VERTICAL
        rowLayout.setPadding(30, 24, 30, 24)

        val tv = TextView(this)
        tv.text = "🏛️ $no ($tip)\nKapasite: $kap | Kat: $kat"
        tv.setTextColor(Color.WHITE)
        tv.layoutParams = LinearLayout.LayoutParams(0, -2, 1f)

        val btnDelete = Button(this)
        btnDelete.text = "Sil"
        btnDelete.setTextColor(Color.WHITE)
        btnDelete.setBackgroundColor(Color.parseColor("#E53935"))
        btnDelete.setPadding(10, 0, 10, 0)
        btnDelete.setOnClickListener {
            salonSil(id)
        }

        rowLayout.addView(tv)
        rowLayout.addView(btnDelete)
        card.addView(rowLayout)
        listContainer.addView(card)
    }

    private fun salonSil(derslikId: Int) {
        if (derslikId == -1) return

        Thread {
            try {
                val url = URL("http://10.0.2.2:3000/api/salon-sil")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json;charset=UTF-8")
                conn.doOutput = true

                val json = JSONObject()
                json.put("derslikId", derslikId)

                val os = DataOutputStream(conn.outputStream)
                os.write(json.toString().toByteArray(Charsets.UTF_8))
                os.flush()
                os.close()

                if (conn.responseCode == 200) {
                    runOnUiThread {
                        Toast.makeText(this@SalonIslemleriActivity, "Salon Silindi!", Toast.LENGTH_SHORT).show()
                        fetchSalonlar()
                    }
                }
                conn.disconnect()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }.start()
    }
}