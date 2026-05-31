package com.yasin.sinavtakipsistemi

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.datepicker.MaterialDatePicker
import org.json.JSONObject
import java.io.DataOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*

class GozetmenMazeretActivity : AppCompatActivity() {

    private var secilenTarihAraligi: String = ""
    private var yuklenenDosyaAdi: String = ""
    private var dosyaUri: Uri? = null

    private var startMillis: Long = 0
    private var endMillis: Long = 0

    private val REQ_FILE_PICK = 101

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_gozetmen_mazeret)

        // Önceki sayfadan gönderilen gerçek Personel ID'sini yakalıyoruz
        val aktifPersonelId = intent.getIntExtra("PERSONEL_ID", -1)

        val btnMazeretTarihSec = findViewById<Button>(R.id.btnMazeretTarihSec)
        val etMazeretAciklama = findViewById<EditText>(R.id.etMazeretAciklama)
        val btnUploadDocument = findViewById<Button>(R.id.btnUploadDocument)
        val tvUploadedFileName = findViewById<TextView>(R.id.tvUploadedFileName)
        val btnMazeretGonder = findViewById<Button>(R.id.btnMazeretGonder)
        val btnBackMazeret = findViewById<ImageButton>(R.id.btnBackMazeret)

        btnMazeretTarihSec.setOnClickListener {
            val dateRangePicker = MaterialDatePicker.Builder.dateRangePicker()
                .setTitleText("Mazeretli Olduğunuz Günleri Seçin")
                .build()

            dateRangePicker.show(supportFragmentManager, "MAZERET_DATE_PICKER")

            dateRangePicker.addOnPositiveButtonClickListener { selection ->
                startMillis = selection.first
                endMillis = selection.second

                val formatter = SimpleDateFormat("dd.MM.yyyy", Locale("tr"))
                val startDate = Date(startMillis)
                val endDate = Date(endMillis)

                secilenTarihAraligi = "${formatter.format(startDate)} - ${formatter.format(endDate)}"
                btnMazeretTarihSec.text = "📅 Seçilen Günler: $secilenTarihAraligi"
            }
        }

        btnUploadDocument.setOnClickListener {
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "*/*"
                val mimeTypes = arrayOf("application/pdf", "image/*")
                putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes)
            }
            startActivityForResult(Intent.createChooser(intent, "Dosya Seçin"), REQ_FILE_PICK)
        }

        btnMazeretGonder.setOnClickListener {
            val aciklama = etMazeretAciklama.text.toString().trim()

            // Güvenlik kontrolü
            if (aktifPersonelId == -1) {
                Toast.makeText(this, "Oturum hatası: Kullanıcı kimliği bulunamadı!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (startMillis == 0L || aciklama.isEmpty()) {
                Toast.makeText(this, "Lütfen mazeret tarihini ve açıklamasını eksiksiz doldurunuz.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnMazeretGonder.isEnabled = false
            btnMazeretGonder.text = "Sisteme İletiliyor..."

            val dbFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val formatliTarih = dbFormatter.format(Date(startMillis)) // Veritabanı tek tarih bekliyor

            Thread {
                try {
                    val apiUrl = "http://10.0.2.2:3000/api/mazeret-ekle"

                    val jsonParam = JSONObject()
                    jsonParam.put("personelId", aktifPersonelId)

                    // 🔥 Veritabanındaki şemana %100 uygun olarak veri yolluyoruz:
                    jsonParam.put("tarih", formatliTarih)
                    jsonParam.put("oturumId", 1) // DB OturumID bekliyor, şimdilik 1 nolu oturum olarak yolluyoruz
                    jsonParam.put("mazeretTuru", aciklama)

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
                            Toast.makeText(this@GozetmenMazeretActivity, "Mazeretiniz veritabanına işlendi!", Toast.LENGTH_LONG).show()
                            finish()
                        }
                    } else {
                        runOnUiThread {
                            Toast.makeText(this@GozetmenMazeretActivity, "Sunucu Hatası: $responseCode", Toast.LENGTH_LONG).show()
                        }
                    }
                    conn.disconnect()

                } catch (e: Exception) {
                    runOnUiThread {
                        Toast.makeText(this@GozetmenMazeretActivity, "Bağlantı Hatası: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                } finally {
                    runOnUiThread {
                        btnMazeretGonder.isEnabled = true
                        btnMazeretGonder.text = "Mazereti Sisteme Bildir 🚨"
                    }
                }
            }.start()
        }

        btnBackMazeret.setOnClickListener {
            finish()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_FILE_PICK && resultCode == Activity.RESULT_OK) {
            data?.data?.let { uri ->
                dosyaUri = uri
                val cursor = contentResolver.query(uri, null, null, null, null)
                if (cursor != null) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (cursor.moveToFirst() && nameIndex != -1) {
                        yuklenenDosyaAdi = cursor.getString(nameIndex)
                    }
                    cursor.close()
                }
                findViewById<TextView>(R.id.tvUploadedFileName).text = "📎 $yuklenenDosyaAdi"
            }
        }
    }
}