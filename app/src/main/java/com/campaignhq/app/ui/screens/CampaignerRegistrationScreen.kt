package com.campaignhq.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.campaignhq.app.data.Campaigner
import com.campaignhq.app.data.CampaignRepository
import com.campaignhq.app.ui.components.CampaignHeader
import kotlinx.coroutines.launch

@Composable
fun CampaignerRegistrationScreen(repository: CampaignRepository) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var llg by remember { mutableStateOf("") }
    var ward by remember { mutableStateOf("") }

    val campaigners by repository.campaigners.collectAsState(initial = emptyList())
    val existingCampaigner = campaigners.firstOrNull()

    val isValid = firstName.isNotBlank() && lastName.isNotBlank() && phone.isNotBlank() &&
        district.isNotBlank() && llg.isNotBlank() && ward.isNotBlank()

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            CampaignHeader(title = "Campaigner Registration", subtitle = "Who is collecting data?")

            if (existingCampaigner != null) {
                // Already registered on this phone — registration is one-time only.
                Column(
                    modifier = Modifier.fillMaxSize().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("This Phone Is Registered", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Each phone can only register one campaigner. This device is already set up — supporter records collected here will be linked to the campaigner below.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                        }
                    }

                    Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                "${existingCampaigner.firstName} ${existingCampaigner.lastName}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(existingCampaigner.phone, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${existingCampaigner.district} • ${existingCampaigner.llg} • ${existingCampaigner.ward}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        OutlinedTextField(firstName, { firstName = it }, label = { Text("First Name") }, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(lastName, { lastName = it }, label = { Text("Last Name") }, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(
                            phone, { phone = it }, label = { Text("Phone") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(district, { district = it }, label = { Text("District") }, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(llg, { llg = it }, label = { Text("LLG") }, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(ward, { ward = it }, label = { Text("Ward") }, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        Button(
                            onClick = {
                                scope.launch {
                                    repository.addCampaigner(
                                        Campaigner(
                                            firstName = firstName.trim(),
                                            lastName = lastName.trim(),
                                            phone = phone.trim(),
                                            district = district.trim(),
                                            llg = llg.trim(),
                                            ward = ward.trim()
                                        )
                                    )
                                    firstName = ""; lastName = ""; phone = ""; district = ""; llg = ""; ward = ""
                                    snackbarHostState.showSnackbar("Campaigner saved — registration is now locked on this phone")
                                }
                            },
                            enabled = isValid,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save Campaigner")
                        }
                    }
                    item {
                        Text(
                            "You can only register one campaigner per phone. Once saved, this form won't be shown again on this device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }
    }
}
