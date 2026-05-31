package com.yasin.sinavtakipsistemi

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.io.DataOutputStream
import java.net.HttpURLConnection
import java.net.URL

class ForgotPasswordActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_forgot_password)

        val etForgotEmail = findViewById<EditText>(R.id.etForgotEmail)
        val btnFetchQuestion = findViewById<Button>(R.id.btnFetchQuestion)
        val tvDynamicQuestion = findViewById<TextView>(R.id.tvDynamicQuestion)
        val etForgotAnswer = findViewById<EditText>(R.id.etForgotAnswer)
        val btnVerifyAnswer = findViewById<Button>(R.id.btnVerifyAnswer)
        val tvBackToLoginFromForgot = findViewById<TextView>(R.id.tvBackToLoginFromForgot)

        // 1. AŞAMA: GÜVENLİK SORUSUNU GETİR
        btnFetchQuestion.setOnClickListener {
            val email = etForgotEmail.text.toString().trim()

            if (email.isEmpty()) {
                Toast.makeText(this, "Lütfen önce e-posta adresinizi giriniz.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Arka planda API'den soruyu çek
            Thread {
                try {
                    val apiUrl = "http://10.0.2.2:3000/api/guvenlik-sorusu"
                    val jsonParam = JSONObject()
                    jsonParam.put("eposta", email)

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

                    val responseCode = conn.responseCode
                    if (responseCode == 200) {
                        val responseStr = conn.inputStream.bufferedReader().use { it.readText() }
                        val responseJson = JSONObject(responseStr)
                        val soru = responseJson.getString("soru")

                        runOnUiThread {
                            tvDynamicQuestion.text = soru
                            tvDynamicQuestion.setTextColor(android.graphics.Color.WHITE)
                            Toast.makeText(this@ForgotPasswordActivity, "Soru getirildi!", Toast.LENGTH_SHORT).show()
                        }
                    } else if (responseCode == 404) {
                        runOnUiThread {
                            Toast.makeText(this@ForgotPasswordActivity, "Bu e-posta sistemde kayıtlı değil!", Toast.LENGTH_LONG).show()
                        }
                    } else {
                        runOnUiThread {
                            Toast.makeText(this@ForgotPasswordActivity, "Sunucu Hatası: $responseCode", Toast.LENGTH_LONG).show()
                        }
                    }
                    conn.disconnect()
                } catch (e: Exception) {
                    runOnUiThread {
                        Toast.makeText(this@ForgotPasswordActivity, "Bağlantı kurulamadı: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }.start()
        }

        // 2. AŞAMA: CEVABI DOĞRULA VE YENİ SAYFAYA GEÇ
        btnVerifyAnswer.setOnClickListener {
            val email = etForgotEmail.text.toString().trim()
            val answer = etForgotAnswer.text.toString().trim()

            if (email.isEmpty() || answer.isEmpty()) {
                Toast.makeText(this, "Lütfen e-posta ve cevap alanlarını doldurunuz.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            Thread {
                try {
                    val apiUrl = "http://10.0.2.2:3000/api/cevabi-dogrula"
                    val jsonParam = JSONObject()
                    jsonParam.put("eposta", email)
                    jsonParam.put("cevap", answer)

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

                    val responseCode = conn.responseCode
                    if (responseCode == 200) {
                        runOnUiThread {
                            Toast.makeText(this@ForgotPasswordActivity, "Doğrulama başarılı!", Toast.LENGTH_SHORT).show()

                            val intent = Intent(this@ForgotPasswordActivity, ChangePasswordActivity::class.java)
                            // Hangi mailin şifresi değişecekse onu diğer ekrana gönderiyoruz
                            intent.putExtra("EPOSTA", email)
                            startActivity(intent)
                            finish()
                        }
                    } else if (responseCode == 401) {
                        runOnUiThread {
                            Toast.makeText(this@ForgotPasswordActivity, "Güvenlik cevabı yanlış!", Toast.LENGTH_LONG).show()
                        }
                    } else {
                        runOnUiThread {
                            Toast.makeText(this@ForgotPasswordActivity, "Sunucu Hatası: $responseCode", Toast.LENGTH_LONG).show()
                        }
                    }
                    conn.disconnect()
                } catch (e: Exception) {
                    runOnUiThread {
                        Toast.makeText(this@ForgotPasswordActivity, "Bağlantı kurulamadı: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }.start()
        }

        tvBackToLoginFromForgot.setOnClickListener {
            finish()
        }
    }
}