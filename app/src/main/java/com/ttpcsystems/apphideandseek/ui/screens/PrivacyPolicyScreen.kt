package com.ttpcsystems.apphideandseek.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ttpcsystems.apphideandseek.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.privacy_policy_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .padding(16.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(text = "Privacy Policy", style = MaterialTheme.typography.headlineSmall)
            Text(text = "Last Updated: January 2026", style = MaterialTheme.typography.labelMedium)
            
            Text(
                text = "TTPC Systems (\"we\", \"our\", or \"us\") is committed to protecting your privacy. " +
                        "This Privacy Policy explains how we handle information in the App Hide And Seek application.",
                style = MaterialTheme.typography.bodyMedium
            )
            
            PolicySection(
                title = "1. Information Collection",
                content = "We do not collect, store, or transmit any personal information or data from your device. " +
                        "All app selection data remains locally on your device."
            )
            
            PolicySection(
                title = "2. Permissions",
                content = "The app requires certain permissions to function (e.g., QUERY_ALL_PACKAGES, USE_BIOMETRIC). " +
                        "These are used solely for the purpose of identifying and managing app visibility as requested by you."
            )
            
            PolicySection(
                title = "3. Third-Party Services",
                content = "The app does not use any third-party analytics, tracking, or advertising services."
            )
            
            PolicySection(
                title = "4. Data Security",
                content = "The app uses biometric authentication to protect access to its features. We do not have access to your biometric data; " +
                        "it is handled securely by the Android system."
            )
            
            PolicySection(
                title = "5. Contact Us",
                content = "If you have any questions about this Privacy Policy, please contact us at tomtravers@ttpc-systems.com."
            )
        }
    }
}

@Composable
fun PolicySection(title: String, content: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        Text(text = content, style = MaterialTheme.typography.bodyMedium)
    }
}
