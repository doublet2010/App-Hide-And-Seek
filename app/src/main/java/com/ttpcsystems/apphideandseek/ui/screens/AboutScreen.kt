package com.ttpcsystems.apphideandseek.ui.screens

import androidx.compose.foundation.layout.*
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
fun AboutScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.about_title)) },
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
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = "Developer: ${stringResource(R.string.developer_name)}", style = MaterialTheme.typography.bodyLarge)
            Text(text = "Company: ${stringResource(R.string.company_name)}", style = MaterialTheme.typography.bodyLarge)
            Text(text = "Email: ${stringResource(R.string.email)}", style = MaterialTheme.typography.bodyLarge)
            Text(text = stringResource(R.string.copyright), style = MaterialTheme.typography.bodyLarge)
            Text(text = stringResource(R.string.license), style = MaterialTheme.typography.bodyLarge)
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                text = "App Hide And Seek is a utility designed to help you manage your app visibility. " +
                        "Please note that hiding apps requires device administrator permissions and might not work on all devices.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
