package com.example.cybersecurityassistant

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cybersecurityassistant.data.AppPermissionInfo
import com.example.cybersecurityassistant.data.NetworkSecurityInfo
import com.example.cybersecurityassistant.data.PasswordStrengthInfo
import com.example.cybersecurityassistant.data.SecurityRepository
import com.example.cybersecurityassistant.data.SecurityTip
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SecurityUiState(
    val apps: List<AppPermissionInfo> = emptyList(),
    val networkInfo: NetworkSecurityInfo = NetworkSecurityInfo(),
    val passwordStrength: PasswordStrengthInfo = PasswordStrengthInfo(),
    val securityTips: List<SecurityTip> = SecurityTip.defaults,
    val isLoadingApps: Boolean = false,
    val securityScore: Int = 0
)

class SecurityViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SecurityRepository(application)

    private val _uiState = MutableStateFlow(SecurityUiState())
    val uiState: StateFlow<SecurityUiState> = _uiState.asStateFlow()

    fun refreshAll() {
        refreshNetworkInfo()
        refreshInstalledApps()
    }

    private fun calculateScore() {
        _uiState.update { state ->
            var score = 100
            
            // Network deductions
            if (state.networkInfo.isWifiSecure == false) score -= 20
            if (state.networkInfo.isWifiSecure == null) score -= 10
            
            // App deductions
            val dangerousApps = state.apps.count { it.isDangerous }
            score -= (dangerousApps * 2).coerceAtMost(30)
            
            // Password deductions
            score -= (4 - state.passwordStrength.score) * 10
            
            state.copy(securityScore = score.coerceIn(0, 100))
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingApps = true) }
            val apps = repository.getInstalledAppsWithPermissions()
            _uiState.update { state ->
                state.copy(
                    apps = apps,
                    isLoadingApps = false
                )
            }
            calculateScore()
        }
    }

    fun refreshNetworkInfo() {
        viewModelScope.launch {
            val networkInfo = repository.getNetworkSecurityInfo()
            _uiState.update { it.copy(networkInfo = networkInfo) }
            calculateScore()
        }
    }

    fun evaluatePassword(password: String) {
        val passwordStrength = repository.evaluatePassword(password)
        _uiState.update { it.copy(passwordStrength = passwordStrength) }
        calculateScore()
    }
}
