package com.example.cybersecurityassistant.data

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import com.nulabinc.zxcvbn.Strength
import com.nulabinc.zxcvbn.Zxcvbn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.util.Locale

class SecurityRepository(
    private val context: Context
) {

    private val packageManager = context.packageManager
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val wifiManager =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    private val zxcvbn = Zxcvbn()

    private val dangerousPermissions = setOf(
        "android.permission.READ_SMS",
        "android.permission.RECEIVE_SMS",
        "android.permission.SEND_SMS",
        "android.permission.READ_CALL_LOG",
        "android.permission.WRITE_CALL_LOG",
        "android.permission.PROCESS_OUTGOING_CALLS",
        "android.permission.READ_CONTACTS",
        "android.permission.WRITE_CONTACTS",
        "android.permission.GET_ACCOUNTS",
        "android.permission.ACCESS_FINE_LOCATION",
        "android.permission.ACCESS_COARSE_LOCATION",
        "android.permission.RECORD_AUDIO",
        "android.permission.CAMERA",
        "android.permission.READ_EXTERNAL_STORAGE",
        "android.permission.WRITE_EXTERNAL_STORAGE",
        "android.permission.BODY_SENSORS"
    )

    suspend fun getInstalledAppsWithPermissions(): List<AppPermissionInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val packages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getInstalledPackages(
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getInstalledPackages(PackageManager.GET_PERMISSIONS)
            }

            packages
                .asSequence()
                .filterUserVisiblePackages()
                .map { packageInfo ->
                    val appPermissions = packageInfo.requestedPermissions?.toList().orEmpty()
                    val hasDangerous = appPermissions.any { it in dangerousPermissions }

                    AppPermissionInfo(
                        appName = packageInfo.applicationInfo?.loadLabel(packageManager)?.toString() ?: packageInfo.packageName,
                        packageName = packageInfo.packageName,
                        permissions = appPermissions
                            .map(::simplifyPermission)
                            .distinct()
                            .sorted(),
                        isDangerous = hasDangerous
                    )
                }
                .sortedBy { it.appName.lowercase(Locale.getDefault()) }
                .toList()
        }.getOrDefault(emptyList())
    }

    suspend fun getNetworkSecurityInfo(): NetworkSecurityInfo = withContext(Dispatchers.IO) {
        runCatching {
            val activeNetwork = connectivityManager.activeNetwork ?: return@withContext NetworkSecurityInfo()
            val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork)
                ?: return@withContext NetworkSecurityInfo()
            val linkProperties = connectivityManager.getLinkProperties(activeNetwork)

            val networkType = when {
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "WiFi"
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile"
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                else -> "Other"
            }

            val ipAddress = linkProperties
                ?.linkAddresses
                ?.firstOrNull { it.address is Inet4Address }
                ?.address
                ?.hostAddress
                ?: "Unknown"

            if (!capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                return@withContext NetworkSecurityInfo(
                    networkType = networkType,
                    ipAddress = ipAddress,
                    wifiName = "Not on WiFi",
                    isWifiSecure = null,
                    detail = "Open WiFi detection is available when the device is connected to WiFi."
                )
            }

            val currentSsid = getCurrentSsid()
            val currentScan = wifiManager.scanResults.firstOrNull { scanResult ->
                scanResult.SSID == currentSsid
            }
            val isOpenWifi = currentScan?.capabilities?.let(::looksOpenNetwork)

            NetworkSecurityInfo(
                networkType = networkType,
                ipAddress = ipAddress,
                wifiName = currentSsid.ifBlank { "Unknown WiFi" },
                isWifiSecure = isOpenWifi?.not(),
                detail = when (isOpenWifi) {
                    true -> "Warning: the current WiFi appears open or weakly protected."
                    false -> "The current WiFi reports password-based protection."
                    null -> "WiFi security could not be verified. Location or nearby WiFi permission may be missing."
                }
            )
        }.getOrElse {
            NetworkSecurityInfo(
                detail = "Network details are unavailable until Android grants the required network and location access."
            )
        }
    }

    fun evaluatePassword(password: String): PasswordStrengthInfo {
        if (password.isBlank()) {
            return PasswordStrengthInfo()
        }

        val strength: Strength = zxcvbn.measure(password)
        val feedback = buildString {
            append(strength.feedback.warning.takeIf { it.isNotBlank() } ?: "Reasonable baseline.")
            val suggestions = strength.feedback.suggestions
            if (suggestions.isNotEmpty()) {
                append(" ")
                append(suggestions.joinToString(" "))
            }
        }.trim()

        return PasswordStrengthInfo(
            label = when (strength.score) {
                0, 1 -> "Weak"
                2 -> "Medium"
                else -> "Strong"
            },
            score = strength.score,
            feedback = feedback
        )
    }

    private fun Sequence<PackageInfo>.filterUserVisiblePackages(): Sequence<PackageInfo> {
        return filter { packageInfo ->
            packageManager.getLaunchIntentForPackage(packageInfo.packageName) != null
        }
    }

    private fun simplifyPermission(permission: String): String {
        return permission.substringAfterLast('.')
            .replace('_', ' ')
            .lowercase(Locale.getDefault())
            .replaceFirstChar { it.titlecase(Locale.getDefault()) }
    }

    private fun getCurrentSsid(): String {
        @Suppress("DEPRECATION")
        return wifiManager.connectionInfo?.ssid
            ?.removePrefix("\"")
            ?.removeSuffix("\"")
            ?.takeUnless { it == "<unknown ssid>" }
            .orEmpty()
    }

    private fun looksOpenNetwork(capabilities: String): Boolean {
        val normalized = capabilities.uppercase(Locale.getDefault())
        return listOf("WPA", "WEP", "SAE", "EAP", "OWE").none { it in normalized }
    }
}
