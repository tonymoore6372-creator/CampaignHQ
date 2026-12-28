package com.campaignhq.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.campaignhq.app.data.CampaignRepository
import com.campaignhq.app.ui.components.CampaignHeader
import com.campaignhq.app.ui.components.StatPill

@Composable
fun HomeScreen(repository: CampaignRepository, onNavigate: (String) -> Unit) {
    val campaignerCount by repository.campaignerCount.collectAsState(initial = 0)
    val supporterCount by repository.supporterCount.collectAsState(initial = 0)

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        CampaignHeader(
            title = "Time for Change",
            subtitle = "Offline field data, synced on your terms"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-26).dp)
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            StatPill(label = "Campaigners", value = campaignerCount.toString(), modifier = Modifier.weight(1f))
            StatPill(label = "Supporter Records", value = supporterCount.toString(), modifier = Modifier.weight(1f))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .offset(y = (-10).dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Quick Actions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            HomeActionCard(
                icon = Icons.Filled.PersonAdd,
                title = "Register a Campaigner",
                description = "Add a new campaigner for this district/LLG/ward",
                onClick = { onNavigate("campaigner") }
            )
            HomeActionCard(
                icon = Icons.Filled.Group,
                title = "Register a Supporter / Need",
                description = "Record a supporter's name and their personal or ward need",
                onClick = { onNavigate("supporter") }
            )
            HomeActionCard(
                icon = Icons.Filled.Mic,
                title = "Play Campaign Speech",
                description = "Play the campaigner's recorded speech for supporters",
                onClick = { onNavigate("speech") }
            )
            HomeActionCard(
                icon = Icons.Filled.Sync,
                title = "Sync to Google Drive",
                description = "Export CSV / TXT / PDF and upload when you have signal",
                onClick = { onNavigate("sync") }
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                "Works fully offline. Nothing leaves this phone until you choose to sync.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun HomeActionCard(icon: ImageVector, title: String, description: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null)
        }
    }
}
