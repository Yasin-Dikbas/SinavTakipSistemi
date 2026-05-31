package com.yasin.sinavtakipsistemi

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.io.DataOutputStream
import java.net.HttpURLConnection
import java.net.URL

class DersIslemleriActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ders_islemleri)

        val spBolum = findViewById<Spinner>(R.id.spBolum)
        val etDersAd = findViewById<EditText>(R.id.etDersAd)
        val spDonem = findViewById<Spinner>(R.id.spDonem)
        val spSinif = findViewById<Spinner>(R.id.spSinif)
        val etDersKontenjan = findViewById<EditText>(R.id.etDersKontenjan)
        val btnDersKaydet = findViewById<Button>(R.id.btnDersKaydet)
        val btnBackDers = findViewById<ImageButton>(R.id.btnBackDers)

        // 1. DÜŞEN LİSTELERİ (SPINNER) VERİLERLE DOLDURMA

        // Bölüm Listesi
        val bolumler = arrayOf("Yazılım Mühendisliği", "Makine Mühendisliği", "Elektrik Mühendisliği","Mekatronik Mühendisliği","Enerji Sistemleri Mühendisliği")
        val bolumAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, bolumler)
        bolumAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spBolum.adapter = bolumAdapter

        // Dönem Listesi
        val donemler = arrayOf("1. Dönem (Güz)", "2. Dönem (Bahar)", "3. Dönem", "4. Dönem", "5. Dönem", "6. Dönem", "7. Dönem", "8. Dönem")
        val donemAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, donemler)
        donemAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spDonem.adapter = donemAdapter

        // Sınıf Listesi
        val siniflar = arrayOf("1. Sınıf", "2. Sınıf", "3. Sınıf", "4. Sınıf")
        val sinifAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, siniflar)
        sinifAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spSinif.adapter = sinifAdapter

        // 2. AKSİYONLAR

        // Geri Dönüş
        btnBackDers.setOnClickListener {
            finish()
        }

        // Kaydet Butonu (NODE.JS API'YE BAĞLANDI)
        btnDersKaydet.setOnClickListener {
            val tamDersAdi = etDersAd.text.toString().trim()
            val kontenjanStr = etDersKontenjan.text.toString().trim()

            // Çakışma kontrolü güvenliği için boş veri kontrolü
            if (tamDersAdi.isEmpty() || kontenjanStr.isEmpty()) {
                Toast.makeText(this, "Lütfen ders adı ve öğrenci kontenjanını giriniz.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Spinner seçimlerini veritabanı ID'lerine çeviriyoruz (+1 ekleyerek)
            val bolumId = spBolum.selectedItemPosition + 1
            val yariyil = spDonem.selectedItemPosition + 1
            val ogrenciSayisi = kontenjanStr.toIntOrNull() ?: 0

            // "YZM 2126 - Veritabanı" formatını bölüyoruz
            var dersKodu = "GNL"
            var dersAdi = tamDersAdi

            if (tamDersAdi.contains("-")) {
                val parcalar = tamDersAdi.split("-", limit = 2)
                dersKodu = parcalar[0].trim()
                dersAdi = parcalar[1].trim()
            }

            btnDersKaydet.isEnabled = false
            btnDersKaydet.text = "Sisteme İletiliyor..."

            // Arka Planda API İsteği
            Thread {
                try {
                    val apiUrl = "http://10.0.2.2:3000/api/ders-ekle"

                    val jsonParam = JSONObject()
                    jsonParam.put("dersKodu", dersKodu)
                    jsonParam.put("dersAdi", dersAdi)
                    jsonParam.put("ogrenciSayisi", ogrenciSayisi)
                    jsonParam.put("yariyil", yariyil)
                    jsonParam.put("bolumId", bolumId)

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

                    if (conn.responseCode == 201) {
                        runOnUiThread {
                            Toast.makeText(this@DersIslemleriActivity, "Ders başarıyla veritabanına eklendi! 💾", Toast.LENGTH_LONG).show()

                            // Formu resetle
                            etDersAd.text.clear()
                            etDersKontenjan.text.clear()
                            etDersAd.requestFocus()
                        }
                    } else {
                        runOnUiThread {
                            Toast.makeText(this@DersIslemleriActivity, "Sunucu Hatası: ${conn.responseCode}", Toast.LENGTH_LONG).show()
                        }
                    }
                    conn.disconnect()

                } catch (e: Exception) {
                    runOnUiThread {
                        Toast.makeText(this@DersIslemleriActivity, "Bağlantı Hatası: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                } finally {
                    runOnUiThread {
                        btnDersKaydet.isEnabled = true
                        btnDersKaydet.text = "Ders Bilgilerini Kaydet"
                    }
                }
            }.start()
        }
    }
}