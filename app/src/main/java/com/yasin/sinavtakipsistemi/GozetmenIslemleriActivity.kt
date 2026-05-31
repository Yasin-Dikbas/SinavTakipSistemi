package com.yasin.sinavtakipsistemi

import android.content.Intent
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

class GozetmenIslemleriActivity : AppCompatActivity() {

    private lateinit var listContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_gozetmen_islemleri)

        val etGozetmenAd = findViewById<EditText>(R.id.etGozetmenAd)
        val etGozetmenEmail = findViewById<EditText>(R.id.etGozetmenEmail) // Yeni
        val etGozetmenSifre = findViewById<EditText>(R.id.etGozetmenSifre) // Yeni
        val spGozetmenBolum = findViewById<Spinner>(R.id.spGozetmenBolum)
        val etGozetmenMazeret = findViewById<EditText>(R.id.etGozetmenMazeret)
        val btnGozetmenKaydet = findViewById<Button>(R.id.btnGozetmenKaydet)
        val btnMazeretYonetimi = findViewById<Button>(R.id.btnMazeretYonetimi)
        val btnBackGozetmen = findViewById<ImageButton>(R.id.btnBackGozetmen)

        listContainer = findViewById(R.id.dynamicGozetmenListContainer)

        val bolumler = arrayOf("Yazılım Mühendisliği", "Bilgisayar Mühendisliği", "Elektrik-Elektronik Mühendisliği", "Makine Mühendisliği")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, bolumler)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spGozetmenBolum.adapter = adapter

        btnBackGozetmen.setOnClickListener { finish() }

        btnMazeretYonetimi.setOnClickListener {
            val intent = Intent(this, AdminMazeretActivity::class.java)
            startActivity(intent)
        }

        fetchGozetmenler()

        btnGozetmenKaydet.setOnClickListener {
            val adSoyad = etGozetmenAd.text.toString().trim()
            val email = etGozetmenEmail.text.toString().trim()
            val sifre = etGozetmenSifre.text.toString().trim()
            val mazeret = etGozetmenMazeret.text.toString().trim()
            val bolumId = spGozetmenBolum.selectedItemPosition + 1

            if (adSoyad.isEmpty() || email.isEmpty() || sifre.isEmpty()) {
                Toast.makeText(this, "Ad, E-posta ve Şifre alanları zorunludur!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnGozetmenKaydet.isEnabled = false
            btnGozetmenKaydet.text = "Sisteme İletiliyor..."

            Thread {
                try {
                    val url = URL("http://10.0.2.2:3000/api/gozetmen-ekle")
                    val conn = url.openConnection() as HttpURLConnection
                    conn.requestMethod = "POST"
                    conn.setRequestProperty("Content-Type", "application/json;charset=UTF-8")
                    conn.doOutput = true

                    val json = JSONObject()
                    json.put("adSoyad", adSoyad)
                    json.put("eposta", email) // API'ye eklendi
                    json.put("sifre", sifre)  // API'ye eklendi
                    json.put("bolumId", bolumId)
                    json.put("mazeret", mazeret)

                    val os = DataOutputStream(conn.outputStream)
                    os.write(json.toString().toByteArray(Charsets.UTF_8))
                    os.flush()
                    os.close()

                    if (conn.responseCode == 201) {
                        runOnUiThread {
                            Toast.makeText(this@GozetmenIslemleriActivity, "Gözetmen havuza eklendi!", Toast.LENGTH_SHORT).show()
                            etGozetmenAd.text.clear()
                            etGozetmenEmail.text.clear()
                            etGozetmenSifre.text.clear()
                            etGozetmenMazeret.text.clear()
                            fetchGozetmenler()
                        }
                    } else {
                        runOnUiThread { Toast.makeText(this@GozetmenIslemleriActivity, "Hata: ${conn.responseCode}", Toast.LENGTH_LONG).show() }
                    }
                    conn.disconnect()
                } catch (e: Exception) {
                    runOnUiThread { Toast.makeText(this@GozetmenIslemleriActivity, "Bağlantı Hatası!", Toast.LENGTH_SHORT).show() }
                } finally {
                    runOnUiThread {
                        btnGozetmenKaydet.isEnabled = true
                        btnGozetmenKaydet.text = "Gözetmeni Havuza Ekle"
                    }
                }
            }.start()
        }
    }

    private fun fetchGozetmenler() {
        Thread {
            try {
                val url = URL("http://10.0.2.2:3000/api/gozetmenler")
                val conn = url.openConnection() as HttpURLConnection
                if (conn.responseCode == 200) {
                    val reader = BufferedReader(InputStreamReader(conn.inputStream, "UTF-8"))
                    val dataArray = JSONObject(reader.readText()).getJSONArray("data")
                    runOnUiThread {
                        listContainer.removeAllViews()
                        for (i in 0 until dataArray.length()) {
                            val row = dataArray.getJSONObject(i)
                            createGozetmenCard(
                                row.optInt("PersonelID", -1),
                                row.optString("Ad", ""),
                                row.optString("Soyad", ""),
                                row.optString("Unvan", "")
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }.start()
    }

    private fun createGozetmenCard(id: Int, ad: String, soyad: String, unvan: String) {
        val card = CardView(this)
        val params = LinearLayout.LayoutParams(-1, -2)
        params.setMargins(0, 0, 0, 16)
        card.layoutParams = params
        card.radius = 20f
        card.setCardBackgroundColor(Color.parseColor("#3B3B3B"))

        val rowLayout = LinearLayout(this)
        rowLayout.orientation = LinearLayout.HORIZONTAL
        rowLayout.gravity = Gravity.CENTER_VERTICAL
        rowLayout.setPadding(30, 24, 30, 24)

        val tv = TextView(this)
        tv.text = "👤 $unvan $ad $soyad"
        tv.setTextColor(Color.WHITE)
        tv.layoutParams = LinearLayout.LayoutParams(0, -2, 1f)

        val btnDelete = Button(this)
        btnDelete.text = "Sil"
        btnDelete.setTextColor(Color.WHITE)
        btnDelete.setBackgroundColor(Color.parseColor("#E53935"))
        btnDelete.setPadding(10, 0, 10, 0)
        btnDelete.setOnClickListener {
            gozetmenSil(id)
        }

        rowLayout.addView(tv)
        rowLayout.addView(btnDelete)
        card.addView(rowLayout)
        listContainer.addView(card)
    }

    private fun gozetmenSil(personelId: Int) {
        if (personelId == -1) return
        Thread {
            try {
                val url = URL("http://10.0.2.2:3000/api/gozetmen-sil")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json;charset=UTF-8")
                conn.doOutput = true

                val json = JSONObject()
                json.put("personelId", personelId)

                val os = DataOutputStream(conn.outputStream)
                os.write(json.toString().toByteArray(Charsets.UTF_8))
                os.flush()
                os.close()

                if (conn.responseCode == 200) {
                    runOnUiThread {
                        Toast.makeText(this@GozetmenIslemleriActivity, "Gözetmen silindi!", Toast.LENGTH_SHORT).show()
                        fetchGozetmenler()
                    }
                }
                conn.disconnect()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }.start()
    }
}