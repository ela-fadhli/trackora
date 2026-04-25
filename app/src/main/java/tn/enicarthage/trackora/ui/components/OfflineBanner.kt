package tn.enicarthage.trackora.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import tn.enicarthage.trackora.ui.theme.LocalStatusPalette

@Composable
fun OfflineBanner(pendingCount: Int = 0, modifier: Modifier = Modifier) {
    val palette = LocalStatusPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.warning.copy(alpha = 0.18f))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.CloudOff,
            contentDescription = null,
            tint = palette.warning,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "Mode hors ligne — données locales",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (pendingCount > 0) {
            Spacer(Modifier.weight(1f))
            Icon(
                imageVector = Icons.Filled.Sync,
                contentDescription = null,
                tint = palette.warning,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "$pendingCount mise${if (pendingCount > 1) "s" else ""} à jour en attente",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}
