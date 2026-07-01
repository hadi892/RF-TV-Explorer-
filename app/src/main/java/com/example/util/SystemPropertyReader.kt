package com.example.util

import android.annotation.SuppressLint
import android.util.Log

object SystemPropertyReader {
    private const val TAG = "SystemPropertyReader"

    @SuppressLint("PrivateApi")
    fun get(key: String, defaultValue: String = "Unknown"): String {
        return try {
            val systemPropertiesClass = Class.forName("android.os.SystemProperties")
            val getMethod = systemPropertiesClass.getMethod("get", String::class.java, String::class.java)
            getMethod.invoke(systemPropertiesClass, key, defaultValue) as String
        } catch (e: Exception) {
            Log.e(TAG, "Error reading system property $key", e)
            defaultValue
        }
    }

    @SuppressLint("PrivateApi")
    fun getBoolean(key: String, defaultValue: Boolean = false): Boolean {
        return try {
            val systemPropertiesClass = Class.forName("android.os.SystemProperties")
            val getMethod = systemPropertiesClass.getMethod("getBoolean", String::class.java, Boolean::class.java)
            getMethod.invoke(systemPropertiesClass, key, defaultValue) as Boolean
        } catch (e: Exception) {
            Log.e(TAG, "Error reading system boolean property $key", e)
            defaultValue
        }
    }
}
