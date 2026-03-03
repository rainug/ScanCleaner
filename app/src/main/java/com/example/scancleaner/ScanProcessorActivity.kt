package com.example.scancleaner

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.print.PrintHelper
import java.util.concurrent.Executors

class ScanProcessorActivity : AppCompatActivity() {

    private lateinit var previewImage: ImageView
    private lateinit var printButton: Button
    private lateinit var loadingIndicator: ProgressBar
    
    // Store the processed bitmap
    private var cleanBitmap: Bitmap? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_scan_processor)

        previewImage = findViewById(R.id.previewImage)
        printButton = findViewById(R.id.printButton)
        loadingIndicator = findViewById(R.id.loadingIndicator)

        printButton.setOnClickListener {
            printCleanedImage()
        }

        // Check if opened via "Share" or "Open With"
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action
        val type = intent.type

        if (Intent.ACTION_SEND == action && type != null) {
            if (type.startsWith("image/")) {
                // Get the URI from the intent
                val imageUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                }
                
                if (imageUri != null) {
                    processImage(imageUri)
                } else {
                    Toast.makeText(this, R.string.no_image, Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
        } else {
            // Not started via Share intent
            Toast.makeText(this, "Please open an image from your Gallery and Share to this app.", Toast.LENGTH_LONG).show()
        }
    }

    private fun processImage(uri: Uri) {
        loadingIndicator.visibility = View.VISIBLE
        printButton.isEnabled = false
        
        val executor = Executors.newSingleThreadExecutor()
        executor.execute {
            try {
                // Decode the image
                val inputStream = contentResolver.openInputStream(uri)
                val originalBitmap = BitmapFactory.decodeStream(inputStream)
                inputStream?.close()

                if (originalBitmap != null) {
                    // Process: Remove light grey
                    val processed = ImageCleaner.cleanImage(originalBitmap)
                    cleanBitmap = processed
                    
                    runOnUiThread {
                        previewImage.setImageBitmap(processed)
                        loadingIndicator.visibility = View.GONE
                        printButton.isEnabled = true
                    }
                } else {
                    runOnUiThread {
                        Toast.makeText(this@ScanProcessorActivity, "Failed to decode image", Toast.LENGTH_SHORT).show()
                        loadingIndicator.visibility = View.GONE
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                runOnUiThread {
                    Toast.makeText(this@ScanProcessorActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    loadingIndicator.visibility = View.GONE
                }
            }
        }
    }

    private fun printCleanedImage() {
        cleanBitmap?.let { bitmap ->
            val printHelper = PrintHelper(this)
            // FIT so the whole document is visible on paper
            printHelper.scaleMode = PrintHelper.SCALE_MODE_FIT
            // This launches the System Print Dialog
            printHelper.printBitmap("Cleaned Scan Job", bitmap)
        }
    }
}
