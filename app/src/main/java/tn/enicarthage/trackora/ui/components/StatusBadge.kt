package tn.enicarthage.trackora.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import tn.enicarthage.trackora.data.model.EtatLivraison

@Composable
fun StatusBadge(
    etat: EtatLivraison,
    modifier: Modifier = Modifier,
    big: Boolean = false
) {
    val bg = etat.color()
    val onColor = Color.White
    val pad = if (big) 12.dp else 8.dp
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(if (big) 12.dp else 8.dp))
            .background(bg)
            .padding(horizontal = pad, vertical = if (big) 6.dp else 4.dp)
    ) {
        Text(
            text = etat.label,
            style = if (big) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelMedium,
            color = onColor
        )
    }
}
