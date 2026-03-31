package com.example.cybersecurityassistant.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.cybersecurityassistant.SecurityViewModel
import com.example.cybersecurityassistant.data.AppPermissionInfo
import com.example.cybersecurityassistant.data.NetworkSecurityInfo
import com.example.cybersecurityassistant.data.SecurityTip

private enum class Destination(
    val route: String,
    val label: String
) {
    Dashboard("dashboard", "Dashboard"),
    Permissions("permissions", "Permissions"),
    Password("password", "Password"),
    Tips("tips", "Tips")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CyberSecurityApp(
    viewModel: SecurityViewModel = viewModel(),
    onRefresh: () -> Unit,
    onRequestPermissions: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val navController = rememberNavController()
    val destinations = Destination.entries
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Cyber Security Assistant") }
            )
        },
        bottomBar = {
            NavigationBar {
                destinations.forEach { destination ->
                    NavigationBarItem(
                        selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = when (destination) {
                                    Destination.Dashboard -> Icons.Rounded.Dashboard
                                    Destination.Permissions -> Icons.Rounded.Security
                                    Destination.Password -> Icons.Rounded.Key
                                    Destination.Tips -> Icons.Rounded.TipsAndUpdates
                                },
                                contentDescription = destination.label
                            )
                        },
                        label = { Text(destination.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        val isDark = isSystemInDarkTheme()
        val bgColors = if (isDark) {
            listOf(Color(0xFF081C2A), Color(0xFF0E2D3D), Color(0xFF16252C))
        } else {
            listOf(Color(0xFFE0F2F1), Color(0xFFB2DFDB), Color(0xFFF4F7F8))
        }

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(bgColors))
                .padding(innerPadding),
            color = Color.Transparent
        ) {
            NavHost(
                navController = navController,
                startDestination = Destination.Dashboard.route
            ) {
                composable(Destination.Dashboard.route) {
                    DashboardScreen(
                        networkInfo = uiState.networkInfo,
                        appCount = uiState.apps.size,
                        securityScore = uiState.securityScore,
                        onRefresh = onRefresh,
                        onRequestPermissions = onRequestPermissions
                    )
                }
                composable(Destination.Permissions.route) {
                    PermissionScannerScreen(
                        apps = uiState.apps,
                        isLoading = uiState.isLoadingApps,
                        onRefresh = viewModel::refreshInstalledApps
                    )
                }
                composable(Destination.Password.route) {
                    PasswordCheckerScreen(
                        label = uiState.passwordStrength.label,
                        feedback = uiState.passwordStrength.feedback,
                        score = uiState.passwordStrength.score,
                        onPasswordChange = viewModel::evaluatePassword
                    )
                }
                composable(Destination.Tips.route) {
                    SecurityTipsScreen(tips = uiState.securityTips)
                }
            }
        }
    }
}

@Composable
private fun DashboardScreen(
    networkInfo: NetworkSecurityInfo,
    appCount: Int,
    securityScore: Int,
    onRefresh: () -> Unit,
    onRequestPermissions: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SecurityScoreCard(score = securityScore)
        }
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)
                ),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Device Security Snapshot",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Quick checks for app permissions, password quality, and network safety.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AssistChip(
                            onClick = onRefresh,
                            label = { Text("Refresh") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Refresh, contentDescription = null)
                            }
                        )
                        AssistChip(
                            onClick = onRequestPermissions,
                            label = { Text("Grant WiFi Access") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Lock, contentDescription = null)
                            }
                        )
                    }
                }
            }
        }
        item {
            SummaryCard(
                title = "Installed Apps Scanned",
                value = appCount.toString(),
                supporting = "User-visible apps with declared permissions"
            )
        }
        item {
            NetworkCard(networkInfo = networkInfo)
        }
    }
}

@Composable
private fun SecurityScoreCard(score: Int) {
    val animatedScore by animateIntAsState(targetValue = score, label = "score")
    val scoreColor = when {
        score >= 80 -> Color(0xFF2E7D32)
        score >= 50 -> Color(0xFFF9A825)
        else -> Color(0xFFB3261E)
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(80.dp)
                    .background(scoreColor.copy(alpha = 0.15f), CircleShape)
            ) {
                Text(
                    text = "$animatedScore",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = scoreColor
                )
            }
            Column {
                Text(
                    text = "Overall Security Score",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = when {
                        score >= 80 -> "Your device looks mostly secure."
                        score >= 50 -> "Some security improvements recommended."
                        else -> "Security attention required."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PermissionScannerScreen(
    apps: List<AppPermissionInfo>,
    isLoading: Boolean,
    onRefresh: () -> Unit
) {
    var showDangerousOnly by remember { mutableStateOf(false) }
    val visibleApps = if (showDangerousOnly) {
        apps.filter { it.isDangerous }
    } else {
        apps
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = showDangerousOnly,
                onClick = { showDangerousOnly = !showDangerousOnly },
                label = { Text("Highlight dangerous") },
                leadingIcon = if (showDangerousOnly) {
                    { Icon(Icons.Rounded.Warning, contentDescription = null, modifier = Modifier.size(18.dp)) }
                } else null
            )
            AssistChip(
                onClick = onRefresh,
                label = { Text("Scan again") },
                leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) }
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(visibleApps, key = { it.packageName }) { app ->
                    PermissionAppCard(app = app)
                }
            }
        }
    }
}

@Composable
private fun PasswordCheckerScreen(
    label: String,
    feedback: String,
    score: Int,
    onPasswordChange: (String) -> Unit
) {
    var password by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Password Strength Checker",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        onPasswordChange(it)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Enter password") },
                    visualTransformation = PasswordVisualTransformation()
                )
                SummaryCard(
                    title = "Strength",
                    value = label,
                    supporting = "Score: $score / 4"
                )
                Text(
                    text = feedback,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SecurityTipsScreen(
    tips: List<SecurityTip>
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(tips, key = { it.title }) { tip ->
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        modifier = Modifier.size(28.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = tip.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = tip.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionAppCard(app: AppPermissionInfo) {
    val borderColor by animateColorAsState(
        targetValue = if (app.isDangerous) Color(0xFFB3261E).copy(alpha = 0.4f) else Color.Transparent,
        label = "border"
    )

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
        ),
        border = if (app.isDangerous) {
            androidx.compose.foundation.BorderStroke(2.dp, borderColor)
        } else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (app.isDangerous) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = "Dangerous",
                        tint = Color(0xFFB3261E),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Text(
                text = app.packageName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
            Text(
                text = if (app.permissions.isEmpty()) {
                    "Permissions: None declared"
                } else {
                    "Permissions: ${app.permissions.joinToString()}"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun NetworkCard(networkInfo: NetworkSecurityInfo) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Network Security Check",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Network Type: ${networkInfo.networkType}",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "IP Address: ${networkInfo.ipAddress}",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "WiFi: ${networkInfo.wifiName}",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = when (networkInfo.isWifiSecure) {
                    true -> "WiFi Status: Protected"
                    false -> "WiFi Status: Open / Risky"
                    null -> "WiFi Status: Unknown"
                },
                color = when (networkInfo.isWifiSecure) {
                    true -> Color(0xFF2E7D32)
                    false -> Color(0xFFB3261E)
                    null -> Color(0xFF6B7280)
                },
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = networkInfo.detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SummaryCard(
    title: String,
    value: String,
    supporting: String
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }
    }
}
