package com.yasin.sinavtakipsistemi

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.io.DataOutputStream
import java.net.HttpURLConnection
import java.net.URL

class LoginActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        val rgRole = findViewById<RadioGroup>(R.id.rgRole)
        val etUsername = findViewById<EditText>(R.id.etUsername)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val tvForgotPassword = findViewById<TextView>(R.id.tvForgotPassword)
        val tvRegister = findViewById<TextView>(R.id.tvRegister)

        // Giriş Butonu Tıklama Olayı
        btnLogin.setOnClickListener {
            val eposta = etUsername.text.toString().trim()
            val sifre = etPassword.text.toString().trim()

            if (eposta.isEmpty() || sifre.isEmpty()) {
                Toast.makeText(this, "Lütfen gerekli alanları doldurunuz.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val selectedRoleId = rgRole.checkedRadioButtonId
            val secilenRol = if (selectedRoleId == R.id.rbYonetici) "Yonetici" else "Gozetmen"

            Thread {
                try {
                    val apiUrl = "http://10.0.2.2:3000/api/login"
                    val jsonParam = JSONObject()
                    jsonParam.put("eposta", eposta)
                    jsonParam.put("sifre", sifre)

                    val url = URL(apiUrl)
                    val conn = url.openConnection() as HttpURLConnection
                    conn.requestMethod = "POST"
                    conn.setRequestProperty("Content-Type", "application/json;charset=UTF-8")
                    conn.setRequestProperty("Accept", "application/json")
                    conn.doOutput = true
                    conn.doInput = true

                    val os = DataOutputStream(conn.outputStream)
                    os.write(jsonParam.toString().toByteArray(Charsets.UTF_8))
                    os.flush()
                    os.close()

                    val responseCode = conn.responseCode
                    if (responseCode == 200) {
                        val inputStream = conn.inputStream.bufferedReader().use { it.readText() }
                        val responseJson = JSONObject(inputStream)
                        val data = responseJson.getJSONObject("data")

                        val gercekRol = data.getString("Rol")
                        val ad = data.getString("Ad")
                        val soyad = data.getString("Soyad")
                        val personelId = data.getInt("PersonelID")

                        // Seçilen rol ile veritabanındaki rol uyuşuyor mu kontrolü
                        if (secilenRol != gercekRol) {
                            runOnUiThread {
                                Toast.makeText(this@LoginActivity, "Hata: Gerçek rolünüz ($gercekRol) seçtiğiniz panele uygun değil!", Toast.LENGTH_LONG).show()
                            }
                            return@Thread
                        }

                        runOnUiThread {
                            Toast.makeText(this@LoginActivity, "Hoş geldin, $ad $soyad!", Toast.LENGTH_SHORT).show()

                            // 🔥 İŞTE DÜZELTİLEN SATIR BURASI (Sıfır yerine 'o' harfi)
                            if (gercekRol == "Yonetici") {
                                val intent = Intent(this@LoginActivity, AdminHomeActivity::class.java)
                                intent.putExtra("ADMIN_NAME", "$ad $soyad")
                                intent.putExtra("PERSONEL_ID", personelId)
                                startActivity(intent)
                                finish()
                            } else {
                                val intent = Intent(this@LoginActivity, ObserverHomeActivity::class.java)
                                intent.putExtra("OBSERVER_NAME", "$ad $soyad")
                                intent.putExtra("PERSONEL_ID", personelId)
                                startActivity(intent)
                                finish()
                            }
                        }
                    } else if (responseCode == 401) {
                        runOnUiThread {
                            Toast.makeText(this@LoginActivity, "E-posta veya şifre hatalı!", Toast.LENGTH_LONG).show()
                        }
                    } else {
                        runOnUiThread {
                            Toast.makeText(this@LoginActivity, "Sunucu Hatası: $responseCode", Toast.LENGTH_LONG).show()
                        }
                    }
                    conn.disconnect()
                } catch (e: Exception) {
                    runOnUiThread {
                        Toast.makeText(this@LoginActivity, "Bağlantı kurulamadı: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }.start()
        }

        // Şifremi Unuttum Tıklama Olayı
        tvForgotPassword.setOnClickListener {
            val intent = Intent(this, ForgotPasswordActivity::class.java)
            startActivity(intent)
        }

        // Kayıt Ol Tıklama Olayı
        tvRegister.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
        }
    }
}