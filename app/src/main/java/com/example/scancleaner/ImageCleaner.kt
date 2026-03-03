package com.example.scancleaner

import android.graphics.Bitmap
import android.graphics.Color

object ImageCleaner {

    /**
     * Processes the bitmap to remove light grey backgrounds, turning them white.
     * @param inputBitmap The shared image
     * @param threshold The brightness threshold (0-255). Pixels brighter than this become white.
     *                  Default 200 covers light grey.
     */
    fun cleanImage(inputBitmap: Bitmap, threshold: Int = 210): Bitmap {
        val width = inputBitmap.width
        val height = inputBitmap.height
        
        // Create a mutable copy if needed, but we'll create a new one from array
        val pixels = IntArray(width * height)
        inputBitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        for (i in pixels.indices) {
            val pixel = pixels[i]
            // Extract RGB
            val r = (pixel shr 16) and 0xFF
            val g = (pixel shr 8) and 0xFF
            val b = pixel and 0xFF

            // calculate luminance
            // Y = 0.299R + 0.587G + 0.114B
            // Integer approximation: (R*299 + G*587 + B*114) / 1000
            val lum = (r * 299 + g * 587 + b * 114) / 1000

            if (lum > threshold) {
                // Turn to pure white
                pixels[i] = Color.WHITE // 0xFFFFFFFF
            } else {
                // Increase contrast optionally? For now, keep as is.
                // To make text darker (remove noise):
                // if (lum < 100) pixels[i] = Color.BLACK else pixels[i] = pixel
                
                // Just keep original to be safe
                pixels[i] = pixel
            }
        }

        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }
}
