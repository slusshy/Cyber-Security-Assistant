package com.example.cybersecurityassistant.data

data class AppPermissionInfo(
    val appName: String,
    val packageName: String,
    val permissions: List<String>,
    val isDangerous: Boolean = false
)

data class NetworkSecurityInfo(
    val networkType: String = "Unavailable",
    val ipAddress: String = "Unknown",
    val wifiName: String = "Not connected",
    val isWifiSecure: Boolean? = null,
    val detail: String = "Connect to a network to inspect security."
)

data class PasswordStrengthInfo(
    val label: String = "Enter a password",
    val score: Int = 0,
    val feedback: String = "We will estimate how resistant the password is to guessing."
)

data class SecurityTip(
    val title: String,
    val description: String
) {
    companion object {
        val defaults = listOf(
            SecurityTip(
                title = "Avoid unknown public WiFi",
                description = "Open hotspots can expose traffic to snooping and impersonation."
            ),
            SecurityTip(
                title = "Use strong passwords",
                description = "Long passphrases with varied characters are harder to crack."
            ),
            SecurityTip(
                title = "Enable 2FA",
                description = "A second factor reduces account takeover risk if a password leaks."
            ),
            SecurityTip(
                title = "Keep apps updated",
                description = "Security patches close known vulnerabilities in apps and Android."
            )
        )
    }
}
