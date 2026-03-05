package com.example.scancleaner

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult

class MainActivity : AppCompatActivity() {

    private lateinit var scannerLauncher: ActivityResultLauncher<IntentSenderRequest>

    private val selectImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            processAndPrint(it)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Scanner Launcher initialisieren
        scannerLauncher = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val scanningResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
                
                // Wir nehmen hier die erste Seite. Bei Multi-Scan könnten wir alle durchgehen.
                scanningResult?.pages?.let { pages ->
                    if (pages.isNotEmpty()) {
                        // Für dieses Beispiel verarbeiten wir die erste Seite
                        processAndPrint(pages[0].imageUri)
                    }
                }
            }
        }

        findViewById<Button>(R.id.btn_open_gallery).setOnClickListener {
            selectImageLauncher.launch("image/*")
        }

        findViewById<Button>(R.id.btn_start_scan).setOnClickListener {
            startDocumentScan(isMultiPage = false)
        }

        findViewById<Button>(R.id.btn_multi_scan).setOnClickListener {
            startDocumentScan(isMultiPage = true)
        }
    }

    private fun startDocumentScan(isMultiPage: Boolean) {
        val options = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setPageLimit(if (isMultiPage) 50 else 1) // Bis zu 50 Seiten bei Multi-Scan
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()

        val scanner = GmsDocumentScanning.getClient(options)
        
        scanner.getStartScanIntent(this)
            .addOnSuccessListener { intentSender ->
                scannerLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Fehler: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun processAndPrint(uri: Uri) {
        val intent = Intent(this, ScanProcessorActivity::class.java).apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_STREAM, uri)
            type = "image/*"
        }
        startActivity(intent)
    }
}
