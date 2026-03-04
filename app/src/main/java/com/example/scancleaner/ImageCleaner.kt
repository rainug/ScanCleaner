package com.example.scancleaner

import android.graphics.Bitmap
import org.opencv.android.Utils
import org.opencv.core.*
import org.opencv.imgproc.Imgproc
import kotlin.math.max
import kotlin.math.sqrt

object ImageCleaner {

    fun processDocument(inputBitmap: Bitmap): Bitmap {
        val src = Mat()
        Utils.bitmapToMat(inputBitmap, src)

        // 1. Dokument finden und entzerren
        val warped = findAndWarpDocument(src)
        
        // 2. Bereinigen (Schatten entfernen)
        val gray = Mat()
        Imgproc.cvtColor(warped, gray, Imgproc.COLOR_RGBA2GRAY)
        
        val clean = Mat()
        Imgproc.adaptiveThreshold(
            gray,
            clean,
            255.0,
            Imgproc.ADAPTIVE_THRESH_GAUSSIAN_C,
            Imgproc.THRESH_BINARY,
            21,
            15
        )

        // Ergebnis konvertieren
        val outputBitmap = Bitmap.createBitmap(clean.cols(), clean.rows(), Bitmap.Config.ARGB_8888)
        Utils.matToBitmap(clean, outputBitmap)

        // Release Mats
        src.release()
        warped.release()
        gray.release()
        clean.release()

        return outputBitmap
    }

    private fun findAndWarpDocument(src: Mat): Mat {
        val gray = Mat()
        Imgproc.cvtColor(src, gray, Imgproc.COLOR_RGBA2GRAY)
        
        // Rauschen reduzieren
        Imgproc.GaussianBlur(gray, gray, Size(5.0, 5.0), 0.0)
        
        // Kanten finden
        val edged = Mat()
        Imgproc.Canny(gray, edged, 75.0, 200.0)

        // Konturen finden
        val contours = mutableListOf<MatOfPoint>()
        val hierarchy = Mat()
        Imgproc.findContours(edged, contours, hierarchy, Imgproc.RETR_LIST, Imgproc.CHAIN_APPROX_SIMPLE)
        
        // Nach Fläche sortieren
        contours.sortByDescending { Imgproc.contourArea(it) }

        var docContour: MatOfPoint2f? = null
        for (c in contours) {
            val c2f = MatOfPoint2f(*c.toArray())
            val peri = Imgproc.arcLength(c2f, true)
            val approx = MatOfPoint2f()
            Imgproc.approxPolyDP(c2f, approx, 0.02 * peri, true)

            if (approx.total() == 4L) {
                docContour = approx
                break
            }
        }

        val result = if (docContour != null) {
            warpPerspective(src, docContour)
        } else {
            src.clone() // Falls nichts gefunden wurde, Original behalten
        }

        gray.release()
        edged.release()
        hierarchy.release()
        return result
    }

    private fun warpPerspective(src: Mat, approx: MatOfPoint2f): Mat {
        val points = approx.toArray()
        
        // Punkte sortieren: [top-left, top-right, bottom-right, bottom-left]
        val orderedPoints = sortPoints(points)
        
        val tl = orderedPoints[0]
        val tr = orderedPoints[1]
        val br = orderedPoints[2]
        val bl = orderedPoints[3]

        // Breite und Höhe des neuen Bildes berechnen
        val widthA = sqrt(((br.x - bl.x) * (br.x - bl.x)) + ((br.y - bl.y) * (br.y - bl.y)))
        val widthB = sqrt(((tr.x - tl.x) * (tr.x - tl.x)) + ((tr.y - tl.y) * (tr.y - tl.y)))
        val maxWidth = max(widthA.toInt(), widthB.toInt())

        val heightA = sqrt(((tr.x - br.x) * (tr.x - br.x)) + ((tr.y - br.y) * (tr.y - br.y)))
        val heightB = sqrt(((tl.x - bl.x) * (tl.x - bl.x)) + ((tl.y - bl.y) * (tl.y - bl.y)))
        val maxHeight = max(heightA.toInt(), heightB.toInt())

        val dst = MatOfPoint2f(
            Point(0.0, 0.0),
            Point(maxWidth.toDouble() - 1, 0.0),
            Point(maxWidth.toDouble() - 1, maxHeight.toDouble() - 1),
            Point(0.0, maxHeight.toDouble() - 1)
        )

        val srcPoints = MatOfPoint2f(*orderedPoints)
        val transformationMatrix = Imgproc.getPerspectiveTransform(srcPoints, dst)
        val warped = Mat()
        Imgproc.warpPerspective(src, warped, transformationMatrix, Size(maxWidth.toDouble(), maxHeight.toDouble()))

        return warped
    }

    private fun sortPoints(points: Array<Point>): Array<Point> {
        val sorted = Array(4) { Point() }
        
        // Summe (x+y) -> min ist top-left, max ist bottom-right
        val sum = points.map { it.x + it.y }
        val minSumIdx = sum.indexOf(sum.minOrNull() ?: 0.0)
        val maxSumIdx = sum.indexOf(sum.maxOrNull() ?: 0.0)
        sorted[0] = points[minSumIdx]
        sorted[2] = points[maxSumIdx]

        // Differenz (y-x) -> min ist top-right, max ist bottom-left
        val diff = points.map { it.y - it.x }
        val minDiffIdx = diff.indexOf(diff.minOrNull() ?: 0.0)
        val maxDiffIdx = diff.indexOf(diff.maxOrNull() ?: 0.0)
        sorted[1] = points[minDiffIdx]
        sorted[3] = points[maxDiffIdx]

        return sorted
    }
    
    fun cleanImage(inputBitmap: Bitmap): Bitmap {
        return processDocument(inputBitmap)
    }
}
