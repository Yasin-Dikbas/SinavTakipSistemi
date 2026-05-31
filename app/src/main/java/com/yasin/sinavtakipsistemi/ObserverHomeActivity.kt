package com.yasin.sinavtakipsistemi

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView

class ObserverHomeActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_observer_home)

        val tvObserverName = findViewById<TextView>(R.id.tvObserverName)
        val btnObserverLogout = findViewById<CardView>(R.id.btnObserverLogout)
        val cardGorevSorgula = findViewById<CardView>(R.id.cardGorevSorgula)
        val cardMazeretOlustur = findViewById<CardView>(R.id.cardMazeretOlustur)

        // Giriş yapan kullanıcının adını ve ID'sini alıyoruz
        val gelenGozetmenAdi = intent.getStringExtra("OBSERVER_NAME") ?: "Sayın Gözetmen"
        val aktifPersonelId = intent.getIntExtra("PERSONEL_ID", -1)

        tvObserverName.text = gelenGozetmenAdi

        cardGorevSorgula.setOnClickListener {
            val intent = Intent(this, GozetmenSorguActivity::class.java)
            startActivity(intent)
        }

        // 🔥 MAZERET OLUŞTURMA AKTİF EDİLDİ
        cardMazeretOlustur.setOnClickListener {
            val intent = Intent(this, GozetmenMazeretActivity::class.java)
            // Hangi hocanın mazeret bildirdiğini diğer sayfaya taşıyoruz
            intent.putExtra("PERSONEL_ID", aktifPersonelId)
            startActivity(intent)
        }

        btnObserverLogout.setOnClickListener {
            Toast.makeText(this, "Oturum güvenli bir şekilde kapatıldı.", Toast.LENGTH_SHORT).show()
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }
}