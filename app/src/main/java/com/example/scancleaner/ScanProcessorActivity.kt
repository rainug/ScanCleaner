package com.example.scancleaner

import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.print.PrintHelper
import java.io.OutputStream
import java.util.concurrent.Executors

class ScanProcessorActivity : AppCompatActivity() {

    private lateinit var previewImage: ImageView
    private lateinit var printButton: Button
    private lateinit var btnExportPdf: Button
    private lateinit var loadingIndicator: ProgressBar
    
    private var cleanBitmap: Bitmap? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_scan_processor)

        previewImage = findViewById(R.id.previewImage)
        printButton = findViewById(R.id.printButton)
        btnExportPdf = findViewById(R.id.btnExportPdf)
        loadingIndicator = findViewById(R.id.loadingIndicator)

        printButton.setOnClickListener {
            printCleanedImage()
        }

        btnExportPdf.setOnClickListener {
            exportToPdf()
        }

        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action
        val type = intent.type

        if (Intent.ACTION_SEND == action && type != null) {
            if (type.startsWith("image/")) {
                val imageUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                }
                
                if (imageUri != null) {
                    processImage(imageUri)
                }
            }
        }
    }

    private fun processImage(uri: Uri) {
        loadingIndicator.visibility = View.VISIBLE
        
        val executor = Executors.newSingleThreadExecutor()
        executor.execute {
            try {
                val inputStream = contentResolver.openInputStream(uri)
                val originalBitmap = BitmapFactory.decodeStream(inputStream)
                inputStream?.close()

                if (originalBitmap != null) {
                    // Hier nutzen wir immer noch die ImageCleaner-Logik (OpenCV oder Fallback)
                    // für das letzte Quäntchen "Weißheit"
                    val processed = ImageCleaner.cleanImage(originalBitmap)
                    cleanBitmap = processed
                    
                    runOnUiThread {
                        previewImage.setImageBitmap(processed)
                        loadingIndicator.visibility = View.GONE
                        printButton.isEnabled = true
                        btnExportPdf.isEnabled = true
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun exportToPdf() {
        val bitmap = cleanBitmap ?: return
        
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(bitmap.width, bitmap.height, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        
        val canvas = page.canvas
        canvas.drawBitmap(bitmap, 0f, 0f, null)
        pdfDocument.finishPage(page)

        val fileName = "Scan_${System.currentTimeMillis()}.pdf"
        
        try {
            val outputStream: OutputStream?
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOCUMENTS)
                }
                val uri = contentResolver.insert(MediaStore.Files.getContentUri("external"), contentValues)
                outputStream = uri?.let { contentResolver.openOutputStream(it) }
            } else {
                val path = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
                val file = java.io.File(path, fileName)
                outputStream = java.io.FileOutputStream(file)
            }

            outputStream?.use { 
                pdfDocument.writeTo(it)
                Toast.makeText(this, "PDF gespeichert in Dokumente", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Fehler: ${e.message}", Toast.LENGTH_SHORT).show()
        } finally {
            pdfDocument.close()
        }
    }

    private fun printCleanedImage() {
        cleanBitmap?.let { bitmap ->
            val printHelper = PrintHelper(this)
            printHelper.scaleMode = PrintHelper.SCALE_MODE_FIT
            printHelper.printBitmap("Cleaned Scan Job", bitmap)
        }
    }
}
