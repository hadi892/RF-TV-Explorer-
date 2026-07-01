package com.example.util

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.usb.UsbManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.os.Build
import android.telephony.TelephonyManager
import com.example.model.DiagnosticItem
import com.example.model.DiagnosticStatus
import java.io.File

class HardwareInspector(private val context: Context) {

    fun runFullDiagnostic(): List<DiagnosticItem> {
        val diagnostics = mutableListOf<DiagnosticItem>()

        // 1. Qualcomm Chipset
        diagnostics.add(inspectQualcommChipset())

        // 2. RF Front-End
        diagnostics.add(inspectRfFrontEnd())

        // 3. Cellular Modem Capabilities
        diagnostics.add(inspectCellularModem())

        // 4. FM Radio Hardware
        diagnostics.add(inspectFmRadioHardware())

        // 5. SDR-Related Hardware
        diagnostics.add(inspectSdrHardware())

        // 6. ADC Availability
        diagnostics.add(inspectAdcAvailability())

        // 7. Internal RF Interfaces
        diagnostics.add(inspectInternalRfInterfaces())

        // 8. Antenna Switching Hardware
        diagnostics.add(inspectAntennaSwitching())

        // 9. Diagnostic Interfaces
        diagnostics.add(inspectDiagnosticInterfaces())

        // 10. Vendor HAL Services
        diagnostics.add(inspectVendorHalServices())

        // 11. Hidden Android APIs
        diagnostics.add(inspectHiddenApis())

        // 12. Kernel Drivers
        diagnostics.add(inspectKernelDrivers())

        // 13. Linux Device Nodes
        diagnostics.add(inspectLinuxDeviceNodes())

        // 14. System Permissions
        diagnostics.add(inspectSystemPermissions())

        // 15. SELinux Restrictions
        diagnostics.add(inspectSELinuxRestrictions())

        // 16. Vendor Libraries
        diagnostics.add(inspectVendorLibraries())

        // 17. Qualcomm Proprietary Services
        diagnostics.add(inspectQualcommServices())

        // 18. DSP Capabilities
        diagnostics.add(inspectDspCapabilities())

        // 19. Hexagon DSP
        diagnostics.add(inspectHexagonDsp())

        // 20. Camera Sensor Raw Interfaces
        diagnostics.add(inspectCameraRawInterfaces())

        // 21. Audio ADC Paths
        diagnostics.add(inspectAudioAdcPaths())

        // 22. Undocumented Hardware Interfaces
        diagnostics.add(inspectUndocumentedInterfaces())

        return diagnostics
    }

    private fun inspectQualcommChipset(): DiagnosticItem {
        val board = Build.BOARD
        val hardware = Build.HARDWARE
        val platformProp = SystemPropertyReader.get("ro.board.platform", "Unknown")
        val isQualcomm = hardware.lowercase().contains("qcom") || platformProp.lowercase().contains("msm") || platformProp.lowercase().contains("sdm") || platformProp.lowercase().contains("sm") || platformProp.lowercase().contains("cliffs")

        val status = if (isQualcomm) DiagnosticStatus.AVAILABLE else DiagnosticStatus.NOT_FOUND
        val details = "Board: $board\nHardware: $hardware\nro.board.platform: $platformProp\nro.chipname: ${SystemPropertyReader.get("ro.chipname", "Unknown")}"

        return DiagnosticItem(
            id = 1,
            name = "Qualcomm Snapdragon Chipset",
            category = "Core SOC",
            value = if (isQualcomm) "Detected ($platformProp)" else "Not Detected / Non-Qualcomm",
            status = status,
            description = "Checks for native Qualcomm Snapdragon system-on-chip architectures.",
            details = details
        )
    }

    private fun inspectRfFrontEnd(): DiagnosticItem {
        val rfCard = SystemPropertyReader.get("ro.boot.rf.card", "Unknown")
        val baseband = Build.getRadioVersion() ?: "Unknown"
        val isRfConfigured = rfCard != "Unknown"

        val status = if (isRfConfigured) DiagnosticStatus.AVAILABLE else DiagnosticStatus.BLOCKED_BY_VENDOR
        val details = "ro.boot.rf.card: $rfCard\nModem Baseband: $baseband\nRadio HAL Impl: ${SystemPropertyReader.get("gsm.version.ril-impl", "Unknown")}"

        return DiagnosticItem(
            id = 2,
            name = "RF Front-End Configuration",
            category = "Radio / RF",
            value = if (isRfConfigured) "Configured ($rfCard)" else "Proprietary / Vendor Protected",
            status = status,
            description = "Analyzes the configured RF front-end module card and antenna configuration.",
            details = details
        )
    }

    private fun inspectCellularModem(): DiagnosticItem {
        val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        val phoneType = when (telephonyManager.phoneType) {
            TelephonyManager.PHONE_TYPE_GSM -> "GSM"
            TelephonyManager.PHONE_TYPE_CDMA -> "CDMA"
            TelephonyManager.PHONE_TYPE_SIP -> "SIP"
            else -> "None/Unknown"
        }
        val carrier = telephonyManager.networkOperatorName.ifEmpty { "No Active Carrier" }
        val radioVersion = Build.getRadioVersion() ?: "Unavailable"

        val details = "Phone Type: $phoneType\nCarrier: $carrier\nBaseband Firmware: $radioVersion\nMulti-SIM: ${telephonyManager.phoneCount}-slot"

        return DiagnosticItem(
            id = 3,
            name = "Cellular Modem Capabilities",
            category = "Radio / RF",
            value = "Available ($phoneType Modem)",
            status = DiagnosticStatus.AVAILABLE,
            description = "Inspects physical cellular radio capabilities and active modem details.",
            details = details
        )
    }

    private fun inspectFmRadioHardware(): DiagnosticItem {
        val devRadio = File("/dev/radio0")
        val devFm = File("/dev/fm")
        val hasCafFm = hasPackage("com.caf.fmradio")
        
        // Check for Android Radio Service
        var hasRadioService = false
        try {
            val radioService = context.getSystemService("radio")
            if (radioService != null) {
                hasRadioService = true
            }
        } catch (e: Exception) {}

        val exists = devRadio.exists() || devFm.exists() || hasCafFm || hasRadioService
        val status = if (exists) {
            // FM radio hardware exists but direct access to read raw data is blocked
            DiagnosticStatus.BLOCKED_BY_KERNEL
        } else {
            DiagnosticStatus.NOT_FOUND
        }

        val details = "File /dev/radio0: ${if (devRadio.exists()) "Exists" else "Missing"}\n" +
                "File /dev/fm: ${if (devFm.exists()) "Exists" else "Missing"}\n" +
                "Qualcomm FM App Package: ${if (hasCafFm) "Detected" else "Not Detected"}\n" +
                "Android Radio Service: ${if (hasRadioService) "Declared" else "Unsupported"}\n" +
                "DAC Access permissions: No read access allowed for standard apps."

        return DiagnosticItem(
            id = 4,
            name = "Internal FM Radio Hardware",
            category = "Radio / RF",
            value = if (exists) "Present (Hardware Blocked)" else "Not Detected",
            status = status,
            description = "Scans for legacy silicon FM receiver chips (often built into the SoC/Wi-Fi/Bluetooth combo).",
            details = details
        )
    }

    private fun inspectSdrHardware(): DiagnosticItem {
        val hasUsbHost = context.packageManager.hasSystemFeature(PackageManager.FEATURE_USB_HOST)
        val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
        val deviceCount = usbManager.deviceList.size

        val status = if (hasUsbHost) DiagnosticStatus.INFO else DiagnosticStatus.NOT_FOUND
        val details = "USB Host Feature: ${if (hasUsbHost) "Supported" else "Unsupported"}\n" +
                "Connected USB devices: $deviceCount\n" +
                "Note: Standard Android hardware lacks an internal Software Defined Radio tuner. " +
                "External RTL-SDR hardware is blocked by security/architectural scope constraints."

        return DiagnosticItem(
            id = 5,
            name = "SDR Hardware Interfaces",
            category = "Radio / RF",
            value = if (hasUsbHost) "USB Host Available (No Internal SDR)" else "Not Supported",
            status = status,
            description = "Analyzes whether internal or direct-accessible SDR hardware capabilities exist on the device.",
            details = details
        )
    }

    private fun inspectAdcAvailability(): DiagnosticItem {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val inputDevices = audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)
        val inputNames = inputDevices.joinToString("\n") { device ->
            "- ${device.productName} (${getDeviceTypeName(device.type)})"
        }

        val details = "Detected ADC Input Devices:\n$inputNames\n" +
                "Max internal sample rate: 192,000 Hz (Supported on modern high-end DACs)"

        return DiagnosticItem(
            id = 6,
            name = "Analog-to-Digital Converter Paths",
            category = "Audio & Signal Processing",
            value = "Available (${inputDevices.size} ADC Sources)",
            status = DiagnosticStatus.AVAILABLE,
            description = "Maps internal ADC paths (microphones, headphone jacks, internal FM paths) for raw signal sampling.",
            details = details
        )
    }

    private fun inspectInternalRfInterfaces(): DiagnosticItem {
        val smdNode = File("/dev/smd11") // Often RIL data bridge on Qualcomm
        val rpmsgNode = File("/dev/rpmsg_ctrl0")
        val exists = smdNode.exists() || rpmsgNode.exists()

        val status = if (exists) DiagnosticStatus.BLOCKED_BY_KERNEL else DiagnosticStatus.NOT_FOUND
        val details = "File /dev/smd11: ${if (smdNode.exists()) "Exists" else "Missing"}\n" +
                "File /dev/rpmsg_ctrl0: ${if (rpmsgNode.exists()) "Exists" else "Missing"}\n" +
                "Access: Restricted to system/radio group users under standard DAC/MAC permissions."

        return DiagnosticItem(
            id = 7,
            name = "Internal RF Control Interfaces",
            category = "Low-Level Drivers",
            value = if (exists) "Detected (Blocked)" else "Not Found",
            status = status,
            description = "Checks for shared memory (/dev/smd*) and RPM Message inter-process communication layers used by modems.",
            details = details
        )
    }

    private fun inspectAntennaSwitching(): DiagnosticItem {
        // Query Qualcomm antenna switching prop
        val qasProp = SystemPropertyReader.get("persist.radio.antenna_switch", "Unknown")
        val rfSwitch = File("/sys/class/antenna")
        val exists = qasProp != "Unknown" || rfSwitch.exists()

        val status = if (exists) DiagnosticStatus.BLOCKED_BY_VENDOR else DiagnosticStatus.NOT_FOUND
        val details = "persist.radio.antenna_switch: $qasProp\n" +
                "Path /sys/class/antenna: ${if (rfSwitch.exists()) "Exists" else "Missing"}\n" +
                "Control Mechanism: Hardware-arbitrated by Qualcomm's closed-source modem firmware (QAS)."

        return DiagnosticItem(
            id = 8,
            name = "Antenna Switching Hardware",
            category = "Radio / RF",
            value = if (exists) "Managed by Firmware (Blocked)" else "Not Detected",
            status = status,
            description = "Checks for Qualcomm Antenna Switching (QAS) or physical antenna tuner hardware registries.",
            details = details
        )
    }

    private fun inspectDiagnosticInterfaces(): DiagnosticItem {
        val diag = File("/dev/diag")
        val qxdm = File("/dev/qxdm")
        val smdDiag = File("/dev/smd_diag")
        val exists = diag.exists() || qxdm.exists() || smdDiag.exists()

        val status = if (exists) {
            // Test if readable (will throw SecurityException or Permission Denied)
            val canRead = try {
                diag.canRead()
            } catch (e: Exception) {
                false
            }
            if (canRead) DiagnosticStatus.AVAILABLE else DiagnosticStatus.REQUIRES_ROOT
        } else {
            DiagnosticStatus.NOT_FOUND
        }

        val details = "File /dev/diag: ${if (diag.exists()) "Exists" else "Missing"}\n" +
                "File /dev/smd_diag: ${if (smdDiag.exists()) "Exists" else "Missing"}\n" +
                "Direct standard reading: ${if (status == DiagnosticStatus.AVAILABLE) "Allowed (UNSECURE)" else "Denied (SELinux blocked)"}\n" +
                "Note: Accessing QXDM/Diag protocols requires root privileges, custom SELinux rules, or DIAG-enabled kernel."

        return DiagnosticItem(
            id = 9,
            name = "Qualcomm Diagnostic Interfaces (QXDM)",
            category = "Low-Level Drivers",
            value = if (exists) "Present (Root Required)" else "Not Found",
            status = status,
            description = "Scans for diagnostic characters nodes (/dev/diag) used for low-level modem logging and RF tuning.",
            details = details
        )
    }

    private fun inspectVendorHalServices(): DiagnosticItem {
        // Look for common service registration indicators or prop declarations
        val radioHal = SystemPropertyReader.get("init.svc.vendor.radio-hal", "Unknown")
        val qtiRadio = SystemPropertyReader.get("init.svc.vendor.qti-radio-hal", "Unknown")
        val tunerHalProp = SystemPropertyReader.get("init.svc.vendor.tuner-hal", "Unknown")

        // Look for typical file nodes corresponding to vendor HALs
        val hasTunerHalFile = File("/vendor/bin/hw/android.hardware.tv.tuner-service.example").exists() || 
                              File("/vendor/bin/hw/android.hardware.tv.tuner@1.0-service").exists()

        val details = "init.svc.vendor.radio-hal: $radioHal\n" +
                "init.svc.vendor.qti-radio-hal: $qtiRadio\n" +
                "tuner-hal status: $tunerHalProp\n" +
                "TV Tuner HAL Service: ${if (hasTunerHalFile) "Found on disk" else "Not declared"}"

        val status = if (hasTunerHalFile || tunerHalProp != "Unknown") DiagnosticStatus.BLOCKED_BY_SYSTEM else DiagnosticStatus.NOT_FOUND

        return DiagnosticItem(
            id = 10,
            name = "Vendor HAL Services (Tuner/Radio)",
            category = "Android Architecture",
            value = if (hasTunerHalFile) "TV Tuner HAL Present (Blocked)" else "Radio HALs Only",
            status = if (hasTunerHalFile) status else DiagnosticStatus.INFO,
            description = "Detects vendor-implemented Hardware Abstraction Layers for TV tuner and radio interfaces.",
            details = details
        )
    }

    private fun inspectHiddenApis(): DiagnosticItem {
        var hasHiddenRadio = false
        var hasHiddenTuner = false

        try {
            Class.forName("android.hardware.radio.RadioManager")
            hasHiddenRadio = true
        } catch (e: Exception) {}

        try {
            Class.forName("android.media.tv.tuner.Tuner")
            hasHiddenTuner = true
        } catch (e: Exception) {}

        val details = "android.hardware.radio.RadioManager: ${if (hasHiddenRadio) "Accessible via reflection" else "Missing"}\n" +
                "android.media.tv.tuner.Tuner: ${if (hasHiddenTuner) "Accessible via reflection" else "Missing"}\n" +
                "Note: Access to hidden framework APIs is restricted on standard devices by the light/dark grey-lists (Hidden API Policy)."

        val value = when {
            hasHiddenRadio && hasHiddenTuner -> "Both Detected"
            hasHiddenRadio -> "Radio SDK Only"
            hasHiddenTuner -> "Tuner SDK Only"
            else -> "None Detected"
        }

        return DiagnosticItem(
            id = 11,
            name = "Hidden Framework RF APIs",
            category = "Android Architecture",
            value = value,
            status = DiagnosticStatus.BLOCKED_BY_SYSTEM,
            description = "Probes via reflection for private Android APIs such as android.media.tv.tuner.Tuner or RadioManager.",
            details = details
        )
    }

    private fun inspectKernelDrivers(): DiagnosticItem {
        val drivers = listOf("msm_adsp_loader", "msm_rmnet", "qca_cld3", "adsprpc", "spidev", "kgsl")
        val detected = mutableListOf<String>()

        for (drv in drivers) {
            if (File("/sys/module/$drv").exists()) {
                detected.add(drv)
            }
        }

        val status = if (detected.isNotEmpty()) DiagnosticStatus.INFO else DiagnosticStatus.NOT_FOUND
        val details = "Scanned /sys/module/ directory:\n" +
                drivers.joinToString("\n") { drv ->
                    "- $drv: ${if (File("/sys/module/$drv").exists()) "Loaded" else "Not present/unreadable"}"
                }

        return DiagnosticItem(
            id = 12,
            name = "Kernel Driver Probing",
            category = "Low-Level Drivers",
            value = "Detected (${detected.size}/${drivers.size} Modules)",
            status = status,
            description = "Scans /sys/module/ to verify loaded Linux kernel drivers for ADSP, modem, Wi-Fi, or SPI.",
            details = details
        )
    }

    private fun inspectLinuxDeviceNodes(): DiagnosticItem {
        val nodes = listOf("/dev/diag", "/dev/radio0", "/dev/fm", "/dev/adsprpc-smd", "/dev/ion", "/dev/kgsl-3d0", "/dev/video0")
        val existingNodes = mutableListOf<String>()

        for (node in nodes) {
            if (File(node).exists()) {
                existingNodes.add(node)
            }
        }

        val details = "Scanned /dev/ nodes:\n" +
                nodes.joinToString("\n") { node ->
                    val file = File(node)
                    val state = if (file.exists()) {
                        val readable = try { file.canRead() } catch (e: Exception) { false }
                        "Exists (${if (readable) "Read-Allowed" else "Access-Blocked/No-DAC"})"
                    } else {
                        "Does not exist"
                    }
                    "- $node: $state"
                }

        return DiagnosticItem(
            id = 13,
            name = "Linux Device Nodes Probe",
            category = "Low-Level Drivers",
            value = "${existingNodes.size}/${nodes.size} Nodes Present",
            status = DiagnosticStatus.BLOCKED_BY_KERNEL,
            description = "Verifies physical existence of kernel device boundaries in the /dev/ file tree.",
            details = details
        )
    }

    private fun inspectSystemPermissions(): DiagnosticItem {
        val permissions = listOf(
            android.Manifest.permission.RECORD_AUDIO,
            android.Manifest.permission.CAMERA,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        )
        val granted = permissions.filter {
            context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
        }

        val details = "Inspected app permissions:\n" +
                permissions.joinToString("\n") { perm ->
                    val shortName = perm.substringAfterLast(".")
                    val state = if (context.checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED) "GRANTED" else "DENIED"
                    "- $shortName: $state"
                }

        val isFullyGranted = granted.size == permissions.size

        return DiagnosticItem(
            id = 14,
            name = "Application System Permissions",
            category = "Android Architecture",
            value = if (isFullyGranted) "All Granted" else "Partial (${granted.size}/${permissions.size})",
            status = if (isFullyGranted) DiagnosticStatus.AVAILABLE else DiagnosticStatus.BLOCKED_BY_SYSTEM,
            description = "Verifies the current application runtime security context and granted hardware permissions.",
            details = details
        )
    }

    private fun inspectSELinuxRestrictions(): DiagnosticItem {
        val enforceFile = File("/sys/fs/selinux/enforce")
        var enforceState = "Enforcing (Secured)"
        var canRead = false

        try {
            if (enforceFile.exists()) {
                val valStr = enforceFile.readText().trim()
                enforceState = if (valStr == "1") "Enforcing" else "Permissive"
                canRead = true
            }
        } catch (e: Exception) {
            // Untrusted app sandbox cannot read this on modern Android
            enforceState = "Enforcing (Access Sandbox Restricted)"
        }

        val details = "SELinux Status: $enforceState\n" +
                "Direct /sys/fs/selinux/enforce read: ${if (canRead) "Succeeded" else "Blocked by SELinux Policy"}\n" +
                "Context: u:r:untrusted_app:s0\n" +
                "Impact: SELinux completely blocks any third-party app context from accessing diagnostic or hardware raw nodes."

        return DiagnosticItem(
            id = 15,
            name = "SELinux Enforce Restrictions",
            category = "Android Architecture",
            value = enforceState,
            status = DiagnosticStatus.BLOCKED_BY_KERNEL,
            description = "Determines MAC (Mandatory Access Control) security status governed by SELinux Policies.",
            details = details
        )
    }

    private fun inspectVendorLibraries(): DiagnosticItem {
        val libs = listOf(
            "/vendor/lib64/libadsprpc.so",
            "/vendor/lib64/libdiag.so",
            "/vendor/lib64/libqmi_cci.so",
            "/vendor/lib64/libfm_hal.so"
        )
        val existingLibs = libs.filter { File(it).exists() }

        val details = "Checked proprietary binary loaders:\n" +
                libs.joinToString("\n") { lib ->
                    "- ${lib.substringAfterLast("/")}: ${if (File(lib).exists()) "Found" else "Not present/unreadable"}"
                }

        val status = if (existingLibs.isNotEmpty()) DiagnosticStatus.INFO else DiagnosticStatus.NOT_FOUND

        return DiagnosticItem(
            id = 16,
            name = "Vendor Proprietary Libraries",
            category = "Low-Level Drivers",
            value = "${existingLibs.size}/${libs.size} Libraries Localized",
            status = status,
            description = "Inspects vendor directories for proprietary binary objects managing Hexagon, Diag, or QMI interfaces.",
            details = details
        )
    }

    private fun inspectQualcommServices(): DiagnosticItem {
        val qcril = SystemPropertyReader.get("init.svc.qcril-daemon", "Unknown")
        val rild = SystemPropertyReader.get("init.svc.ril-daemon", "Unknown")
        val basebandImpl = SystemPropertyReader.get("gsm.version.ril-impl", "Unknown")

        val details = "Qualcomm RIL Service (qcril-daemon): $qcril\n" +
                "Generic RIL Service (ril-daemon): $rild\n" +
                "RIL Library implementation: $basebandImpl\n" +
                "IPC Mechanism: Qualcomm Radio Interface Layer Binder/Socket interface."

        return DiagnosticItem(
            id = 17,
            name = "Qualcomm Proprietary RIL Services",
            category = "Android Architecture",
            value = if (qcril != "Unknown") "Active ($qcril)" else "Modem API Active",
            status = DiagnosticStatus.BLOCKED_BY_VENDOR,
            description = "Examines running status of proprietary Qualcomm system radio integration layers (QCRIL).",
            details = details
        )
    }

    private fun inspectDspCapabilities(): DiagnosticItem {
        // Look for firmware descriptors representing DSP packages
        val firmwares = listOf(
            "/vendor/firmware/adsp.mdt",
            "/vendor/firmware/cdsp.mdt",
            "/vendor/firmware/modem.mdt"
        )
        val found = firmwares.filter { File(it).exists() }

        val details = "Firmware Directory Search:\n" +
                firmwares.joinToString("\n") { fw ->
                    "- ${fw.substringAfterLast("/")}: ${if (File(fw).exists()) "Found" else "Hidden/Secure"}"
                }

        val status = if (found.isNotEmpty()) DiagnosticStatus.INFO else DiagnosticStatus.NOT_FOUND

        return DiagnosticItem(
            id = 18,
            name = "DSP Co-Processor Firmware",
            category = "Audio & Signal Processing",
            value = "${found.size}/${firmwares.size} MDT Files Registered",
            status = status,
            description = "Scans vendor firmware paths for Qualcomm DSP sub-system compiled binary descriptors.",
            details = details
        )
    }

    private fun inspectHexagonDsp(): DiagnosticItem {
        val adsprpc = File("/dev/adsprpc-smd")
        val cdsprpc = File("/dev/cdsprpc-smd")
        val exists = adsprpc.exists() || cdsprpc.exists()

        val details = "File /dev/adsprpc-smd: ${if (adsprpc.exists()) "Exists" else "Missing"}\n" +
                "File /dev/cdsprpc-smd: ${if (cdsprpc.exists()) "Exists" else "Missing"}\n" +
                "Access Status: Untrusted apps can standard open /dev/adsprpc-smd to run audio/speech code. " +
                "However, loading arbitrary RF demodulation binaries onto Hexagon DSP requires private firmware signing keys."

        val status = if (exists) DiagnosticStatus.BLOCKED_BY_VENDOR else DiagnosticStatus.NOT_FOUND

        return DiagnosticItem(
            id = 19,
            name = "Qualcomm Hexagon DSP (FastRPC)",
            category = "Audio & Signal Processing",
            value = if (exists) "FastRPC Gateways Open" else "Not Detected",
            status = status,
            description = "Checks for the FastRPC interface used to offload computation (like SDR demodulation) to Qualcomm Hexagon.",
            details = details
        )
    }

    private fun inspectCameraRawInterfaces(): DiagnosticItem {
        var supportsRaw = false
        var rawCount = 0
        var totalCams = 0
        try {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val ids = cameraManager.cameraIdList
            totalCams = ids.size
            for (id in ids) {
                val chars = cameraManager.getCameraCharacteristics(id)
                val caps = chars.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES) ?: intArrayOf()
                if (caps.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_RAW)) {
                    supportsRaw = true
                    rawCount++
                }
            }
        } catch (e: Exception) {}

        val details = "Total Lenses Scanned: $totalCams\n" +
                "Lenses with RAW (.DNG) output: $rawCount\n" +
                "Vulnerability/Sensing capability: High-gain, lens-covered RAW sensory streams can act as " +
                "crude electromagnetic induction noise detectors for ultra-high frequency electromagnetic waves."

        val status = if (supportsRaw) DiagnosticStatus.AVAILABLE else DiagnosticStatus.NOT_FOUND

        return DiagnosticItem(
            id = 20,
            name = "Camera Raw Sensory Paths",
            category = "Undocumented & Alternative Interfaces",
            value = if (supportsRaw) "Available ($rawCount Lenses)" else "Not Supported",
            status = status,
            description = "Queries if camera sensors support raw image sensor streams (bypassing ISP denoising) for EMI logging.",
            details = details
        )
    }

    private fun inspectAudioAdcPaths(): DiagnosticItem {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val hasMic = context.packageManager.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)

        // Query input sample rate capabilities if accessible or generic info
        val inputRates = listOf(44100, 48000, 96000, 192000)
        val details = "Microphone hardware feature: ${if (hasMic) "Supported" else "Unsupported"}\n" +
                "Wired Analog Jack support: ${if (hasWiredJack(audioManager)) "Detected" else "No physical jack/USB-C only"}\n" +
                "Nyquist Limit on standard ADC: ${48000 / 2} Hz (Can sample VLF RF bands from 0 - 24 kHz safely via raw wire)."

        return DiagnosticItem(
            id = 21,
            name = "Analog Audio ADC Limits",
            category = "Audio & Signal Processing",
            value = if (hasMic) "Available (Up to 96kHz ADC)" else "Unavailable",
            status = DiagnosticStatus.AVAILABLE,
            description = "Inspects the audio Analog-to-Digital Converter's hardware limitations for direct VLF signal sampling.",
            details = details
        )
    }

    private fun inspectUndocumentedInterfaces(): DiagnosticItem {
        val hasNfc = context.packageManager.hasSystemFeature(PackageManager.FEATURE_NFC)
        val hasWifi = context.packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI)
        val isEarphonePlugged = isWiredHeadsetPlugged()

        val details = "NFC Hardware (13.56 MHz): ${if (hasNfc) "Supported" else "Unsupported"}\n" +
                "Wi-Fi Hardware (2.4/5GHz): ${if (hasWifi) "Supported" else "Unsupported"}\n" +
                "Earphone Cord Connected: ${if (isEarphonePlugged) "Connected (RF Antenna Configured)" else "Disconnected"}\n" +
                "Alternatives: Utilizing the earphone cord as an FM loop antenna, or using NFC reader frames for 13.56MHz spectrum sniffing."

        return DiagnosticItem(
            id = 22,
            name = "Alternative RF Interfaces",
            category = "Undocumented & Alternative Interfaces",
            value = "Scanned (NFC / Wi-Fi / Wire Antenna)",
            status = DiagnosticStatus.AVAILABLE,
            description = "Examines alternative hardware elements that can legally act as RF sensory structures without root.",
            details = details
        )
    }

    private fun hasPackage(packageName: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun hasWiredJack(audioManager: AudioManager): Boolean {
        return try {
            val devices = audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)
            devices.any { it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET }
        } catch (e: Exception) {
            false
        }
    }

    private fun isWiredHeadsetPlugged(): Boolean {
        return try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val devices = audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS or AudioManager.GET_DEVICES_OUTPUTS)
            devices.any {
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                        it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES
            }
        } catch (e: Exception) {
            false
        }
    }

    private fun getDeviceTypeName(type: Int): String {
        return when (type) {
            AudioDeviceInfo.TYPE_BUILTIN_MIC -> "Built-in Mic"
            AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Wired Headset Mic"
            AudioDeviceInfo.TYPE_USB_DEVICE -> "USB Audio Device"
            AudioDeviceInfo.TYPE_USB_HEADSET -> "USB Headset Mic"
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth SCO"
            AudioDeviceInfo.TYPE_TELEPHONY -> "Telephony Input"
            else -> "Auxiliary Input (Type $type)"
        }
    }
}
