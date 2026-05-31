package com.yasin.sinavtakipsistemi

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView

class AdminHomeActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_home)

        val btnAdminLogout = findViewById<Button>(R.id.btnAdminLogout)
        val cardDersIslemleri = findViewById<CardView>(R.id.cardDersIslemleri)
        val cardGozetmenIslemleri = findViewById<CardView>(R.id.cardGozetmenIslemleri)
        val cardSalonIslemleri = findViewById<CardView>(R.id.cardSalonIslemleri)
        val cardTakvimOlustur = findViewById<CardView>(R.id.cardTakvimOlustur)

        // 1. DERS İŞLEMLERİ PANELİ
        cardDersIslemleri.setOnClickListener {
            val intent = Intent(this, DersIslemleriActivity::class.java)
            startActivity(intent)
        } // 🔥 HATA BURADAYDI: Bu parantez kapalı olmadığı için diğerleri bunun içinde esir kalmıştı!

        // 2. GÖZETMEN İŞLEMLERİ PANELİ
        cardGozetmenIslemleri.setOnClickListener {
            val intent = Intent(this, GozetmenIslemleriActivity::class.java)
            startActivity(intent)
        }

        // 3. SALON İŞLEMLERİ PANELİ
        cardSalonIslemleri.setOnClickListener {
            val intent = Intent(this, SalonIslemleriActivity::class.java)
            startActivity(intent)
        }

        // 4. SINAV TAKVİMİ OLUŞTURMA (Gerçek Sayfaya Bağlandı!)
        cardTakvimOlustur.setOnClickListener {
            val intent = Intent(this, ScheduleActivity::class.java)
            startActivity(intent)
        }

        // 5. SAĞ ÜST KÖŞE: GÜVENLİ ÇIKIŞ BUTONU
        btnAdminLogout.setOnClickListener {
            Toast.makeText(this, "Oturum güvenli bir şekilde kapatıldı.", Toast.LENGTH_SHORT).show()

            // Kullanıcıyı tekrar giriş ekranına atıp arkadaki tüm sayfaları temizliyoruz
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }
}