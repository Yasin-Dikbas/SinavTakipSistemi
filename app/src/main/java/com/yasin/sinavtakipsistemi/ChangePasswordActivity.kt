package com.yasin.sinavtakipsistemi

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.io.DataOutputStream
import java.net.HttpURLConnection
import java.net.URL

class ChangePasswordActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_change_password)

        // 🔥 ÖNCEKİ SAYFADAN GELEN E-POSTAYI YAKALIYORUZ
        val email = intent.getStringExtra("EPOSTA") ?: ""

        val etNewPassword = findViewById<EditText>(R.id.etNewPassword)
        val etNewPasswordRepeat = findViewById<EditText>(R.id.etNewPasswordRepeat)
        val btnUpdatePassword = findViewById<Button>(R.id.btnUpdatePassword)

        btnUpdatePassword.setOnClickListener {
            val pass = etNewPassword.text.toString().trim()
            val passRepeat = etNewPasswordRepeat.text.toString().trim()

            // Güvenlik önlemi: E-posta boş geldiyse işlemi durdur
            if (email.isEmpty()) {
                Toast.makeText(this, "Güvenlik hatası: Kullanıcı e-postası bulunamadı!", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            // 1. Boşluk Kontrolü
            if (pass.isEmpty() || passRepeat.isEmpty()) {
                Toast.makeText(this, "Lütfen tüm alanları doldurunuz.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 2. Şifre Uyuşmazlık Kontrolü
            if (pass != passRepeat) {
                Toast.makeText(this, "Girilen şifreler birbiriyle uyuşmuyor!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 3. Şifre Uzunluk Kontrolü
            if (pass.length < 6) {
                Toast.makeText(this, "Şifre en az 6 karakter olmalıdır.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 🔥 GERÇEK API İSTEĞİ (NODE.JS'E GİDİYORUZ)
            Thread {
                try {
                    val apiUrl = "http://10.0.2.2:3000/api/sifre-guncelle"
                    val jsonParam = JSONObject()
                    jsonParam.put("eposta", email)
                    jsonParam.put("yeniSifre", pass)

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
                            Toast.makeText(this@ChangePasswordActivity, "Şifreniz başarıyla güncellendi!", Toast.LENGTH_LONG).show()

                            // Başarılı olursa Login ekranına dön ve arka plandaki tüm ekranları temizle
                            val intent = Intent(this@ChangePasswordActivity, LoginActivity::class.java)
                            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            startActivity(intent)
                            finish()
                        }
                    } else if (responseCode == 404) {
                        runOnUiThread {
                            Toast.makeText(this@ChangePasswordActivity, "Kullanıcı bulunamadı, şifre değiştirilemedi.", Toast.LENGTH_LONG).show()
                        }
                    } else {
                        runOnUiThread {
                            Toast.makeText(this@ChangePasswordActivity, "Sunucu Hatası: $responseCode", Toast.LENGTH_LONG).show()
                        }
                    }
                    conn.disconnect()
                } catch (e: Exception) {
                    runOnUiThread {
                        Toast.makeText(this@ChangePasswordActivity, "Bağlantı kurulamadı: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }.start()
        }
    }
}