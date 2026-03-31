# Cyber Security Assistant

A simple Android cybersecurity helper built with Kotlin and Jetpack Compose.

## Features
- Permission scanner for installed launchable apps and their declared permissions
- Network security check for network type, IPv4 address, current WiFi SSID, and best-effort open WiFi detection
- Password strength checker powered by zxcvbn
- Security tips screen with practical cyber hygiene guidance

## Tech Stack
- Kotlin
- Jetpack Compose + Material 3
- Android PackageManager and ConnectivityManager APIs
- zxcvbn password strength library

## Screens
- Dashboard
- Permission Scanner
- Password Checker
- Security Tips

## Notes
- Open WiFi detection is best-effort because newer Android versions restrict WiFi scan details unless location and nearby WiFi permissions are granted.
- `QUERY_ALL_PACKAGES` is included so the permission scanner can inspect installed apps for this assignment.
- Gradle wrapper files are not included in this workspace, so open the project in Android Studio and let it sync with the installed Android Gradle tooling.

## Package
`com.example.cybersecurityassistant`