package tn.enicarthage.trackora.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import tn.enicarthage.trackora.ui.theme.LocalStatusPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableLivraisonCard(
    key: Any,
    onSwipeLivree: () -> Unit,
    onSwipeFailed: () -> Unit,
    content: @Composable () -> Unit
) {
    val palette = LocalStatusPalette.current
    val state = rememberSwipeToDismissBoxState()

    LaunchedEffect(state.currentValue) {
        when (state.currentValue) {
            SwipeToDismissBoxValue.StartToEnd -> {
                onSwipeLivree()
                state.reset()
            }
            SwipeToDismissBoxValue.EndToStart -> {
                onSwipeFailed()
                state.reset()
            }
            else -> {}
        }
    }

    SwipeToDismissBox(
        state = state,
        backgroundContent = {
            val bg: Color = when (state.dismissDirection) {
                SwipeToDismissBoxValue.StartToEnd -> palette.livree
                SwipeToDismissBoxValue.EndToStart -> palette.nonLivree
                else -> Color.Transparent
            }
            val align = if (state.dismissDirection == SwipeToDismissBoxValue.StartToEnd)
                Alignment.CenterStart else Alignment.CenterEnd
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg)
                    .padding(horizontal = 24.dp),
                contentAlignment = align
            ) {
                when (state.dismissDirection) {
                    SwipeToDismissBoxValue.StartToEnd -> Icon(
                        Icons.Filled.CheckCircle, contentDescription = null,
                        tint = Color.White, modifier = Modifier.size(28.dp)
                    )
                    SwipeToDismissBoxValue.EndToStart -> Icon(
                        Icons.Filled.Cancel, contentDescription = null,
                        tint = Color.White, modifier = Modifier.size(28.dp)
                    )
                    else -> {}
                }
            }
        },
        modifier = Modifier.fillMaxWidth()
    ) { content() }
    @Suppress("UNUSED_EXPRESSION") key
}
