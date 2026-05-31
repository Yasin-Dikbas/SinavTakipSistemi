package com.yasin.sinavtakipsistemi

import android.os.Bundle
import android.util.Patterns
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

class RegisterActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        val rgRegisterRole = findViewById<RadioGroup>(R.id.rgRegisterRole)
        val etRegUsername = findViewById<EditText>(R.id.etRegUsername)
        val etRegEmail = findViewById<EditText>(R.id.etRegEmail)
        val etRegPassword = findViewById<EditText>(R.id.etRegPassword)
        val etRegSecurityQuestion = findViewById<EditText>(R.id.etRegSecurityQuestion)
        val etRegSecurityAnswer = findViewById<EditText>(R.id.etRegSecurityAnswer)
        val etRegHint = findViewById<EditText>(R.id.etRegHint)
        val btnRegisterSubmit = findViewById<Button>(R.id.btnRegisterSubmit)
        val tvBackToLogin = findViewById<TextView>(R.id.tvBackToLogin)

        btnRegisterSubmit.setOnClickListener {
            val username = etRegUsername.text.toString().trim()
            val email = etRegEmail.text.toString().trim()
            val password = etRegPassword.text.toString().trim()
            val customQuestion = etRegSecurityQuestion.text.toString().trim()
            val answer = etRegSecurityAnswer.text.toString().trim()
            val hint = etRegHint.text.toString().trim()

            // 1. Validasyon Kontrolü
            if (username.isEmpty() || email.isEmpty() || password.isEmpty() ||
                customQuestion.isEmpty() || answer.isEmpty() || hint.isEmpty()
            ) {
                Toast.makeText(this, "Lütfen tüm alanları doldurunuz.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                etRegEmail.error = "Geçerli bir e-posta giriniz"
                return@setOnClickListener
            }

            val selectedRoleId = rgRegisterRole.checkedRadioButtonId
            val roleName = if (selectedRoleId == R.id.rbRegYonetici) "Yonetici" else "Gozetmen"

            val isimParcalari = username.split(Regex("[ _]"))
            val ad = if (isimParcalari.isNotEmpty()) isimParcalari[0] else username
            val soyad = if (isimParcalari.size > 1) isimParcalari.subList(1, isimParcalari.size).joinToString(" ") else "Belirtilmedi"
            val unvan = if (roleName == "Yonetici") "Yonetici" else "Akademisyen"

            // API İsteği
            Thread {
                try {
                    val apiUrl = "http://10.0.2.2:3000/api/register"
                    val jsonParam = JSONObject()
                    jsonParam.put("eposta", email)
                    jsonParam.put("sifre", password)
                    jsonParam.put("rol", roleName)
                    jsonParam.put("guvenlikSorusu", customQuestion)
                    jsonParam.put("guvenlikCevabi", answer)
                    jsonParam.put("unvan", unvan)
                    jsonParam.put("ad", ad)
                    jsonParam.put("soyad", soyad)
                    jsonParam.put("bolumId", 1)

                    val url = URL(apiUrl)
                    val conn = url.openConnection() as HttpURLConnection
                    conn.requestMethod = "POST"
                    conn.setRequestProperty("Content-Type", "application/json;charset=UTF-8")
                    conn.doOutput = true

                    val os = DataOutputStream(conn.outputStream)
                    os.write(jsonParam.toString().toByteArray(Charsets.UTF_8))
                    os.flush()
                    os.close()

                    val responseCode = conn.responseCode
                    if (responseCode == 201 || responseCode == 200) {
                        runOnUiThread {
                            Toast.makeText(this@RegisterActivity, "Kayıt Başarılı!", Toast.LENGTH_SHORT).show()
                            finish()
                        }
                    } else {
                        val errorMsg = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: "Sunucu Hatası"
                        runOnUiThread {
                            Toast.makeText(this@RegisterActivity, "Hata: $responseCode - $errorMsg", Toast.LENGTH_LONG).show()
                        }
                    }
                    conn.disconnect()
                } catch (e: Exception) {
                    runOnUiThread {
                        Toast.makeText(this@RegisterActivity, "Bağlantı Hatası: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }.start()
        }

        tvBackToLogin.setOnClickListener { finish() }
    }
}