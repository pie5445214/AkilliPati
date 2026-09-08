package com.example.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint

object ResourceHelper {

    fun generateAnimalBitmap(animalType: String, condition: String): Bitmap {
        val width = 400
        val height = 400
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        
        // Background - nice warm paste color
        val bgPaint = Paint().apply {
            color = when (animalType) {
                "Kedi" -> 0xFFFFF1E6.toInt() // Cream
                "Köpek" -> 0xFFFBE4DB.toInt() // Soft Peach
                "Kuş" -> 0xFFE2F0F9.toInt() // Soft Blue
                else -> 0xFFEAEAEA.toInt()
            }
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Draw simple stylized geometry of the animal
        val drawPaint = Paint().apply {
            color = when (animalType) {
                "Kedi" -> 0xFFD35400.toInt() // Orange Cat
                "Köpek" -> 0xFF8D6E63.toInt() // Brown Dog
                "Kuş" -> 0xFF34495E.toInt() // Dark Blue/Gray Seagull
                else -> 0xFF7F8C8D.toInt()
            }
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        // Draw body
        canvas.drawCircle(200f, 230f, 90f, drawPaint)
        // Draw head
        canvas.drawCircle(200f, 120f, 60f, drawPaint)

        // Ears / details
        if (animalType == "Kedi") {
            // Cat triangular ears
            val earPaint = Paint(drawPaint)
            val p1 = android.graphics.Path().apply {
                moveTo(150f, 90f)
                lineTo(130f, 40f)
                lineTo(180f, 80f)
                close()
            }
            canvas.drawPath(p1, earPaint)
            val p2 = android.graphics.Path().apply {
                moveTo(250f, 90f)
                lineTo(270f, 40f)
                lineTo(220f, 80f)
                close()
            }
            canvas.drawPath(p2, earPaint)
        } else if (animalType == "Köpek") {
            // Dog droopy ears
            canvas.drawOval(130f, 90f, 160f, 170f, drawPaint)
            canvas.drawOval(240f, 90f, 270f, 170f, drawPaint)
        } else if (animalType == "Kuş") {
            // Beak
            val beakPaint = Paint().apply {
                color = 0xFFF1C40F.toInt()
                style = Paint.Style.FILL
                isAntiAlias = true
            }
            val path = android.graphics.Path().apply {
                moveTo(200f, 120f)
                lineTo(240f, 130f)
                lineTo(200f, 140f)
                close()
            }
            canvas.drawPath(path, beakPaint)
        }

        // Draw medical condition indicator (like a red cross icon or bandage band)
        val crossPaint = Paint().apply {
            color = 0xFFE74C3C.toInt() // Red Danger cross
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        
        if (condition == "Yaralı" || condition == "Enfeksiyon") {
            // Draw a prominent bandage/red cross on top
            canvas.drawCircle(200f, 230f, 25f, Paint().apply {
                color = 0xFFFFFFFF.toInt()
                style = Paint.Style.FILL
                isAntiAlias = true
            })
            canvas.drawRect(185f, 222f, 215f, 238f, crossPaint)
            canvas.drawRect(192f, 215f, 208f, 245f, crossPaint)
        } else if (condition == "Halsiz") {
            // Draw a sleep/Zz indicator
            val textPaint = Paint().apply {
                color = 0xFF2980B9.toInt()
                textSize = 36f
                isFakeBoldText = true
            }
            canvas.drawText("Zzz..", 250f, 90f, textPaint)
        }

        return bitmap
    }
}
