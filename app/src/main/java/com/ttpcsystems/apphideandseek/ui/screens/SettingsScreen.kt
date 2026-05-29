package com.ttpcsystems.apphideandseek.ui.screens

import android.accounts.AccountManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ttpcsystems.apphideandseek.adb.LocalAdbManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.conscrypt.Conscrypt
import java.security.Security

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: AppListViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    
    var showUnhideConfirm by remember { mutableStateOf(false) }
    var showWizard by remember { mutableStateOf(false) }

    // Initialize Conscrypt for TLS support in Adb pairing
    LaunchedEffect(Unit) {
        if (Security.getProvider("Conscrypt") == null) {
            Security.insertProviderAt(Conscrypt.newProvider(), 1)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(16.dp)
        ) {
            Text(
                text = "Launch Grace Period",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Time (seconds) to wait before re-hiding an app after it leaves the foreground. Helps with multi-app workflows and Google Sign-in.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Slider(
                    value = state.gracePeriodSeconds.toFloat(),
                    onValueChange = { viewModel.setGracePeriod(it.toInt()) },
                    valueRange = 5f..60f,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${state.gracePeriodSeconds}s",
                    modifier = Modifier.padding(start = 16.dp),
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 24.dp))

            Text(
                text = "Setup Assistant",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Having trouble enabling Device Owner mode? Use this wizard to guide you through the process via Local ADB.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            
            Button(
                onClick = { showWizard = true },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            ) {
                Text("Start Device Owner Wizard")
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 24.dp))

            Text(
                text = "Danger Zone",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.error
            )
            
            Button(
                onClick = { showUnhideConfirm = true },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
            ) {
                Text("Unhide All Apps")
            }
        }
    }

    if (showWizard) {
        DeviceOwnerWizard(onDismiss = { showWizard = false })
    }

    if (showUnhideConfirm) {
        AlertDialog(
            onDismissRequest = { showUnhideConfirm = false },
            title = { Text("Unhide All Apps?") },
            text = { Text("This will make all currently hidden apps visible in your system launcher again.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.unhideAllApps()
                        showUnhideConfirm = false
                    }
                ) {
                    Text("Unhide")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnhideConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun DeviceOwnerWizard(onDismiss: () -> Unit) {
    var step by remember { mutableStateOf(1) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val accountManager = remember { AccountManager.get(context) }
    val accounts = remember { accountManager.accounts }

    // State for Local ADB
    var pairingPort by remember { mutableStateOf("") }
    var pairingCode by remember { mutableStateOf("") }
    var adbPort by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf("") }
    var isOperating by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Setup Device Owner (Local ADB)") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                when (step) {
                    1 -> {
                        Text("Step 1: Wireless Debugging", fontWeight = FontWeight.Bold)
                        Text("\n1. Enable Developer Options.")
                        Text("2. Enable 'Wireless Debugging'.")
                        Text("\nYou must use Split-Screen or Floating Window for the next steps so the Pairing Code remains visible.")
                    }
                    2 -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = Color.Red)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("CRITICAL WARNING", color = Color.Red, fontWeight = FontWeight.Bold)
                        }
                        Text("\nAndroid requires ALL accounts and secondary users to be removed before setting a Device Owner.")
                        Text("\nContinuing will check for accounts. You MUST manually remove them in Settings > Passwords & Accounts.")
                        Text("\nYou can add them back immediately after this process.", fontWeight = FontWeight.Bold)
                    }
                    3 -> {
                        Text("Step 3: Local ADB Connection", fontWeight = FontWeight.Bold)
                        Text("\nEnter the details from the Wireless Debugging screen:")
                        
                        OutlinedTextField(
                            value = pairingPort,
                            onValueChange = { pairingPort = it },
                            label = { Text("Pairing Port") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = pairingCode,
                            onValueChange = { pairingCode = it },
                            label = { Text("Pairing Code (6 digits)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = adbPort,
                            onValueChange = { adbPort = it },
                            label = { Text("ADB Port (Main screen)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                        
                        if (statusMessage.isNotEmpty()) {
                            Text(
                                text = statusMessage,
                                color = if (statusMessage.contains("Success")) Color.Green else Color.Red,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                    4 -> {
                        Text("Final Step: Activation", fontWeight = FontWeight.Bold)
                        Text("\nEverything is ready. We will now attempt to set the app as Device Owner via local ADB.")
                        
                        if (statusMessage.isNotEmpty()) {
                            Text(
                                text = statusMessage,
                                color = if (statusMessage.contains("Success")) Color.Green else Color.Red,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (isOperating) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp))
            } else {
                TextButton(
                    onClick = {
                        scope.launch {
                            when (step) {
                                1 -> context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
                                2 -> {
                                    if (accounts.isNotEmpty()) {
                                        context.startActivity(Intent(Settings.ACTION_SYNC_SETTINGS))
                                        return@launch
                                    }
                                }
                                3 -> {
                                    if (pairingPort.isBlank() || pairingCode.isBlank() || adbPort.isBlank()) {
                                        statusMessage = "Please fill all fields."
                                        return@launch
                                    }
                                    isOperating = true
                                    val success = withContext(Dispatchers.IO) {
                                        try {
                                            val manager = LocalAdbManager.getInstance()
                                            manager.pair("127.0.0.1", pairingPort.toInt(), pairingCode)
                                        } catch (e: Exception) {
                                            Log.e("ADB", "Pairing failed", e)
                                            false
                                        }
                                    }
                                    isOperating = false
                                    if (success) {
                                        statusMessage = "Success! Paired with device."
                                        step++
                                    } else {
                                        statusMessage = "Pairing failed. Check ports and code."
                                    }
                                    return@launch
                                }
                                4 -> {
                                    isOperating = true
                                    val result = withContext(Dispatchers.IO) {
                                        try {
                                            val manager = LocalAdbManager.getInstance()
                                            manager.connect("127.0.0.1", adbPort.toInt())
                                            val packageName = context.packageName
                                            val command = "shell:dpm set-device-owner $packageName/.DeviceAdminReceiver"
                                            val stream = manager.openStream(command)
                                            val output = stream.openInputStream().bufferedReader().use { it.readText() }
                                            output.contains("Success")
                                        } catch (e: Exception) {
                                            Log.e("ADB", "Execution failed", e)
                                            false
                                        }
                                    }
                                    isOperating = false
                                    if (result) {
                                        statusMessage = "Success! Device Owner activated."
                                        // Wait a bit and close
                                        kotlinx.coroutines.delay(2000)
                                        onDismiss()
                                    } else {
                                        statusMessage = "Failed to set Device Owner. Are accounts removed?"
                                    }
                                    return@launch
                                }
                            }
                            if (step < 4) step++
                        }
                    }
                ) {
                    Text(if (step == 4) "Activate" else if (step == 3) "Pair" else "Continue")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
