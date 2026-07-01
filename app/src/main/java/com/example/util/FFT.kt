package com.example.util

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object FFT {

    private fun bitReverse(x: DoubleArray, y: DoubleArray, n: Int) {
        var j = 0
        for (i in 0 until n) {
            if (i < j) {
                val tempReal = x[i]
                x[i] = x[j]
                x[j] = tempReal

                val tempImag = y[i]
                y[i] = y[j]
                y[j] = tempImag
            }
            var m = n shr 1
            while (m >= 2 && j >= m) {
                j -= m
                m = m shr 1
            }
            j += m
        }
    }

    /**
     * In-place Radix-2 Cooley-Tukey Forward FFT.
     * x: Real components array (size must be power of 2)
     * y: Imaginary components array (size must be power of 2)
     */
    fun fft(x: DoubleArray, y: DoubleArray) {
        val n = x.size
        if (n == 0 || (n and (n - 1)) != 0) {
            throw IllegalArgumentException("FFT size must be a power of 2")
        }

        bitReverse(x, y, n)

        var len = 2
        while (len <= n) {
            val ang = 2.0 * Math.PI / len
            val wpr = cos(ang)
            val wpi = -sin(ang)

            val halfLen = len shr 1
            for (i in 0 until n step len) {
                var wr = 1.0
                var wi = 0.0
                for (j in 0 until halfLen) {
                    val k = i + j
                    val l = k + halfLen

                    val tr = wr * x[l] - wi * y[l]
                    val ti = wr * y[l] + wi * x[l]

                    x[l] = x[k] - tr
                    y[l] = y[k] - ti
                    x[k] += tr
                    y[k] += ti

                    val nextWr = wr * wpr - wi * wpi
                    val nextWi = wr * wpi + wi * wpr
                    wr = nextWr
                    wi = nextWi
                }
            }
            len = len shl 1
        }
    }

    /**
     * Computes decibel magnitudes of raw short PCM audio.
     * Applies a Hanning window to prevent spectral leakage, executes FFT, and converts to dB.
     */
    fun computeMagnitudeDb(pcm: ShortArray, n: Int): FloatArray {
        val real = DoubleArray(n)
        val imag = DoubleArray(n)

        // Hanning Window
        for (i in 0 until n) {
            val windowValue = 0.5 * (1.0 - cos(2.0 * Math.PI * i / (n - 1)))
            real[i] = pcm[i].toDouble() * windowValue
            imag[i] = 0.0
        }

        fft(real, imag)

        val half = n / 2
        val magnitudes = FloatArray(half)
        val minDb = -100f

        for (i in 0 until half) {
            val r = real[i]
            val im = imag[i]
            val mag = sqrt(r * r + im * im)

            // Normalize dB relative to the full scale amplitude (Short.MAX_VALUE * N / 2)
            val ref = 32768.0 * (n / 2.0)
            val db = if (mag > 0.0) {
                20.0 * kotlin.math.log10(mag / ref)
            } else {
                -100.0
            }
            magnitudes[i] = db.toFloat().coerceIn(minDb, 0f)
        }

        return magnitudes
    }
}
