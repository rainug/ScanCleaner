package com.example.scancleaner

import android.graphics.Bitmap
import android.graphics.Color

object ImageCleaner {

    /**
     * Eine reine Android-Implementierung ohne externe Bibliotheken (wie OpenCV),
     * um Build-Fehler zu vermeiden. Sie entfernt graue Hintergründe und Schatten.
     */
    fun cleanImage(inputBitmap: Bitmap): Bitmap {
        val width = inputBitmap.width
        val height = inputBitmap.height
        val pixels = IntArray(width * height)
        inputBitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        // Schwellenwert für "weiß" (255 ist rein weiß)
        val threshold = 180 

        for (i in pixels.indices) {
            val pixel = pixels[i]
            val r = Color.red(pixel)
            val g = Color.green(pixel)
            val b = Color.blue(pixel)

            // Luminanz berechnen
            val lum = (0.299 * r + 0.587 * g + 0.114 * b).toInt()

            if (lum > threshold) {
                pixels[i] = Color.WHITE
            } else {
                // Kontrast für Text verstärken (schwarzer machen)
                pixels[i] = Color.BLACK
            }
        }

        val outputBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        outputBitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        return outputBitmap
    }

    // Für Abwärtskompatibilität im Code
    fun processDocument(inputBitmap: Bitmap): Bitmap {
        return cleanImage(inputBitmap)
    }
}
