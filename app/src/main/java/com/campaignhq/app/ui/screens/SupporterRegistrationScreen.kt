package com.campaignhq.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.campaignhq.app.data.CampaignRepository
import com.campaignhq.app.data.Supporter
import com.campaignhq.app.ui.components.CampaignHeader
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupporterRegistrationScreen(repository: CampaignRepository) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val campaigners by repository.campaigners.collectAsState(initial = emptyList())
    val supporters by repository.pendingSupporters.collectAsState(initial = emptyList())

    var selectedCampaignerId by remember { mutableStateOf<Long?>(null) }
    var dropdownExpanded by remember { mutableStateOf(false) }
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var personalNeed by remember { mutableStateOf("") }
    var wardNeed by remember { mutableStateOf("") }

    LaunchedEffect(campaigners) {
        if (selectedCampaignerId == null) selectedCampaignerId = campaigners.firstOrNull()?.campaignerId
    }

    val selectedCampaigner = campaigners.find { it.campaignerId == selectedCampaignerId }
    val isValid = selectedCampaignerId != null && firstName.isNotBlank() && lastName.isNotBlank()

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            CampaignHeader(title = "Supporter Registration", subtitle = "Capture a supporter and their need")

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (campaigners.isEmpty()) {
                    item {
                        Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "Register a campaigner first — on the Campaigner tab — before capturing supporter needs.",
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    item {
                        ExposedDropdownMenuBox(
                            expanded = dropdownExpanded,
                            onExpandedChange = { dropdownExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedCampaigner?.let { "${it.firstName} ${it.lastName} (${it.ward})" } ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Collected by") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(expanded = dropdownExpanded, onDismissRequest = { dropdownExpanded = false }) {
                                campaigners.forEach { c ->
                                    DropdownMenuItem(
                                        text = { Text("${c.firstName} ${c.lastName} (${c.ward})") },
                                        onClick = {
                                            selectedCampaignerId = c.campaignerId
                                            dropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                    item {
                        OutlinedTextField(firstName, { firstName = it }, label = { Text("Supporter First Name") }, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(lastName, { lastName = it }, label = { Text("Supporter Last Name") }, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(
                            personalNeed, { personalNeed = it }, label = { Text("Personal Need") },
                            minLines = 2, modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            wardNeed, { wardNeed = it }, label = { Text("Ward Need") },
                            minLines = 2, modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Button(
                            onClick = {
                                val campaignerId = selectedCampaignerId ?: return@Button
                                scope.launch {
                                    repository.addSupporter(
                                        Supporter(
                                            campaignerId = campaignerId,
                                            firstName = firstName.trim(),
                                            lastName = lastName.trim(),
                                            personalNeed = personalNeed.trim(),
                                            wardNeed = wardNeed.trim()
                                        )
                                    )
                                    firstName = ""; lastName = ""; personalNeed = ""; wardNeed = ""
                                    snackbarHostState.showSnackbar("Supporter record saved")
                                }
                            },
                            enabled = isValid,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save Supporter Record")
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Pending Sync (${supporters.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                items(supporters) { s ->
                    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("${s.firstName} ${s.lastName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            if (s.personalNeed.isNotBlank()) Text("Personal: ${s.personalNeed}", style = MaterialTheme.typography.bodyMedium)
                            if (s.wardNeed.isNotBlank()) Text("Ward: ${s.wardNeed}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}
