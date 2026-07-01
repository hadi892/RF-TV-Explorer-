package com.example.model

data class DiagnosticItem(
    val id: Int,
    val name: String,
    val category: String,
    val value: String,
    val status: DiagnosticStatus,
    val description: String,
    val details: String
)

enum class DiagnosticStatus {
    AVAILABLE,
    BLOCKED_BY_SYSTEM,  // Android Framework / API block
    BLOCKED_BY_KERNEL,  // SELinux / Permissions block
    BLOCKED_BY_VENDOR,  // Qualcomm / OEM proprietary locking
    REQUIRES_ROOT,      // Requires elevated permissions
    NOT_FOUND,          // Hardware module not present on device
    INFO                // Informational/Technical details only
}
