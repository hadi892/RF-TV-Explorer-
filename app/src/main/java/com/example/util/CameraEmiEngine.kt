package com.example.util

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.ImageReader
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class CameraEmiEngine(private val context: Context) {
    private val tag = "CameraEmiEngine"

    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var imageReader: ImageReader? = null
    private var backgroundThread: HandlerThread? = null
    private var backgroundHandler: Handler? = null

    private val _emiVariance = MutableStateFlow(0.0f)
    val emiVariance: StateFlow<Float> = _emiVariance

    private val _emiMean = MutableStateFlow(0.0f)
    val emiMean: StateFlow<Float> = _emiMean

    private val _emiSpikes = MutableStateFlow(0)
    val emiSpikes: StateFlow<Int> = _emiSpikes

    private val _isSensing = MutableStateFlow(false)
    val isSensing: StateFlow<Boolean> = _isSensing

    private val _statusMessage = MutableStateFlow("Sensor Offline")
    val statusMessage: StateFlow<String> = _statusMessage

    @SuppressLint("MissingPermission")
    fun startSensing() {
        stopSensing()
        _statusMessage.value = "Initializing Sensor Interface..."

        startBackgroundThread()

        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        try {
            val cameraIds = cameraManager.cameraIdList
            if (cameraIds.isEmpty()) {
                _statusMessage.value = "Error: No physical sensor array detected."
                return
            }

            val cameraId = cameraIds.firstOrNull() ?: cameraIds[0]

            imageReader = ImageReader.newInstance(320, 240, ImageFormat.YUV_420_888, 2)
            imageReader?.setOnImageAvailableListener({ reader ->
                val image = try { reader.acquireLatestImage() } catch (e: Exception) { null }
                if (image != null) {
                    try {
                        val planes = image.planes
                        val buffer = planes[0].buffer
                        val bytes = ByteArray(buffer.remaining())
                        buffer.get(bytes)

                        analyzePixels(bytes)
                    } catch (e: Exception) {
                        Log.e(tag, "Error processing frame: ${e.message}")
                    } finally {
                        image.close()
                    }
                }
            }, backgroundHandler)

            cameraManager.openCamera(cameraId, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    cameraDevice = camera
                    createCaptureSession()
                }

                override fun onDisconnected(camera: CameraDevice) {
                    camera.close()
                    cameraDevice = null
                    _statusMessage.value = "Sensor disconnected."
                    _isSensing.value = false
                }

                override fun onError(camera: CameraDevice, error: Int) {
                    camera.close()
                    cameraDevice = null
                    _statusMessage.value = "Hardware error (code: $error)."
                    _isSensing.value = false
                }
            }, backgroundHandler)

        } catch (e: Exception) {
            Log.e(tag, "Error opening camera: ${e.message}")
            _statusMessage.value = "Sensor Access Denied (Check Permission)"
            _isSensing.value = false
        }
    }

    private fun createCaptureSession() {
        val device = cameraDevice ?: return
        val reader = imageReader ?: return
        try {
            val previewRequestBuilder = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW)
            previewRequestBuilder.addTarget(reader.surface)

            // Lock parameters to maximize sensitivity to hot pixel / EMI noise
            previewRequestBuilder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF)
            previewRequestBuilder.set(CaptureRequest.SENSOR_SENSITIVITY, 3200) // High Gain/ISO
            previewRequestBuilder.set(CaptureRequest.SENSOR_EXPOSURE_TIME, 50000000L) // ~1/20s

            device.createCaptureSession(listOf(reader.surface), object : CameraCaptureSession.StateCallback() {
                override fun onConfigured(session: CameraCaptureSession) {
                    captureSession = session
                    try {
                        session.setRepeatingRequest(previewRequestBuilder.build(), null, backgroundHandler)
                        _isSensing.value = true
                        _statusMessage.value = "Sensing Active (Cover lens for EMI mode)"
                    } catch (e: Exception) {
                        _statusMessage.value = "Sensing Configuration Failed"
                        _isSensing.value = false
                    }
                }

                override fun onConfigureFailed(session: CameraCaptureSession) {
                    _statusMessage.value = "Sensing Channel Negotiate Failed"
                    _isSensing.value = false
                }
            }, backgroundHandler)
        } catch (e: Exception) {
            Log.e(tag, "Error creating capture session: ${e.message}")
            _statusMessage.value = "Error building digital capture pipeline"
            _isSensing.value = false
        }
    }

    private fun analyzePixels(bytes: ByteArray) {
        val size = bytes.size
        if (size == 0) return

        var sum = 0.0
        val step = 16
        var count = 0
        for (i in 0 until size step step) {
            sum += (bytes[i].toInt() and 0xFF)
            count++
        }
        val mean = (sum / count).toFloat()

        var varianceSum = 0.0
        for (i in 0 until size step step) {
            val diff = (bytes[i].toInt() and 0xFF) - mean
            varianceSum += diff * diff
        }
        val variance = (varianceSum / count).toFloat()
        val stdDev = kotlin.math.sqrt(variance)

        // Count pixel variance anomalies exceeding a 3-sigma noise limit
        var spikes = 0
        val threshold = mean + (3 * stdDev) + 12f
        for (i in 0 until size step step) {
            val pixel = (bytes[i].toInt() and 0xFF).toFloat()
            if (pixel > threshold) {
                spikes++
            }
        }

        _emiMean.value = mean
        _emiVariance.value = stdDev
        _emiSpikes.value = spikes
    }

    private fun startBackgroundThread() {
        backgroundThread = HandlerThread("CameraEmiBackground").apply { start() }
        backgroundHandler = Handler(backgroundThread!!.looper)
    }

    fun stopSensing() {
        _isSensing.value = false
        try {
            captureSession?.stopRepeating()
            captureSession?.close()
        } catch (e: Exception) {}
        captureSession = null

        cameraDevice?.close()
        cameraDevice = null

        imageReader?.close()
        imageReader = null

        backgroundThread?.quitSafely()
        try {
            backgroundThread?.join()
        } catch (e: Exception) {}
        backgroundThread = null
        backgroundHandler = null
    }
}
