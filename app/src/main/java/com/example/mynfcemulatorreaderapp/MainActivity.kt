package com.example.mynfcemulatorreaderapp

import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.IsoDep
import android.os.Bundle
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity(), NfcAdapter.ReaderCallback {
    private var nfcAdapter: NfcAdapter? = null
    private lateinit var statusText: TextView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        statusText = findViewById(R.id.statusText)
        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
    }

    override fun onResume() {
        super.onResume()
        // Olvasó mód aktiválása: NFC-A technológia, várakozás nélkül
        nfcAdapter?.enableReaderMode(this, this,
            NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK, null)
    }

    override fun onPause() {
        super.onPause()
        nfcAdapter?.disableReaderMode(this)
    }

    override fun onTagDiscovered(tag: Tag?) {
        val isoDep = IsoDep.get(tag)
        if (isoDep != null) {
            try {
                isoDep.connect()

                // # SELECT AID parancs összeállítása (A0000002471001) - Ez egyezzen meg a HCE alkalmazás (host-apdu-service>aid-group>aid-filter android:name) értékével!!!
                // Formátum: [CLA] [INS] [P1] [P2] [Lc] [Data] [Le]
                val selectCommand = hexStringToByteArray("00A4040007A000000247100100")
                // 2. Parancs küldése az emuláló telefonnak
                val response = isoDep.transceive(selectCommand)

                // 3. Válasz feldolgozása
                val resultHex = response.joinToString("") { "%02X".format(it) }

                runOnUiThread {
                    statusText.text = "Válasz érkezett:\n$resultHex"
                }

                isoDep.close()
            } catch (e: Exception) {
                runOnUiThread { statusText.text = "Hiba: ${e.message}" }
            }
        }
    }

    private fun hexStringToByteArray(s: String): ByteArray {
        val len = s.length
        val data = ByteArray(len / 2)
        for (i in 0 until len step 2) {
            data[i / 2] = ((Character.digit(s[i], 16) shl 4) + Character.digit(s[i + 1], 16)).toByte()
        }
        return data
    }
}