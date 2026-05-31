package com.yasin.sinavtakipsistemi

import android.util.Log
import java.sql.Connection
import java.sql.DriverManager

class DbConnection {

    // KENDİ BİLGİSAYARININ IP ADRESİNİ YAZMALISIN (Örn: 192.168.1.50)
    // Localhost veya 127.0.0.1 mobilde çalışmaz, çünkü telefon/emülatör kendi içini arar!
    private val ip = "192.168.1.100"
    private val port = "1433" // SQL Server varsayılan portu
    private val dbName = "SinavTakipDB" // Senin veritabanının adı

    // SQL Server Authentication bilgileri
    private val username = "sa" // SQL Server kullanıcı adın (genelde sa olur)
    private val password = "senin_sql_sifren" // SQL Server şifren

    fun connect(): Connection? {
        var connection: Connection? = null
        try {
            // jTDS driver'ını ayağa kaldırıyoruz
            Class.forName("net.sourceforge.jtds.jdbc.Driver")

            // Bağlantı cümlesi (Connection String)
            val connectionUrl = "jdbc:jtds:sqlserver://$ip:$port/$dbName"

            // Bağlantıyı başlat
            connection = DriverManager.getConnection(connectionUrl, username, password)
            Log.d("DB_BILGI", "Veritabanına jilet gibi bağlanıldı!")

        } catch (e: Exception) {
            Log.e("DB_HATA", "Bağlantı hatası: ${e.message}")
        }
        return connection
    }
}