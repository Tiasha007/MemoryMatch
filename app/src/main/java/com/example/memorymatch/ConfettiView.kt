package com.example.memorymatch

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import kotlin.random.Random

class ConfettiView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private val colors = intArrayOf(
        Color.RED,
        Color.YELLOW,
        Color.GREEN,
        Color.BLUE,
        Color.MAGENTA,
        Color.CYAN
    )

    private data class Particle(
        var x: Float,
        var y: Float,
        var speed: Float,
        var size: Float,
        var color: Int
    )

    private val particles = mutableListOf<Particle>()

    private var initialized = false

    private fun createParticles() {
        particles.clear()

        repeat(65) {
            particles.add(
                Particle(
                    x = Random.nextFloat() * width,
                    y = Random.nextFloat() * height,
                    speed = Random.nextFloat() * 5f + 2f,
                    size = Random.nextFloat() * 12f + 6f,
                    color = colors.random()
                )
            )
        }

        initialized = true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        if (width == 0 || height == 0) return

        if (!initialized) createParticles()

        particles.forEach { particle ->

            paint.color = particle.color

            canvas.drawRect(
                particle.x,
                particle.y,
                particle.x + particle.size,
                particle.y + particle.size / 2,
                paint
            )

            particle.y += particle.speed
            particle.x += 1.2f

            if (particle.y > height) {
                particle.y = -20f
                particle.x = Random.nextFloat() * width
            }

            if (particle.x > width) {
                particle.x = 0f
            }
        }

        postInvalidateDelayed(30)
    }
}
