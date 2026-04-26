package tn.enicarthage.trackora.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import tn.enicarthage.trackora.BuildConfig
import tn.enicarthage.trackora.data.repository.ThemeMode

private val BRAND_LINES = listOf(
    "Where delivery meets visibility.",
    "Stay in sync. Stay in control.",
    "From dispatch to doorstep — connected.",
    "Control every delivery, in real time."
)

@Composable
fun ProfileMenu(
    isControleur: Boolean,
    currentTheme: ThemeMode,
    onMyProfile: () -> Unit,
    onEditMyInfo: () -> Unit,
    onChangePassword: () -> Unit,
    onSetTheme: (ThemeMode) -> Unit,
    onManageLivreurs: () -> Unit,
    onLogout: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var themeOpen by remember { mutableStateOf(false) }
    val brand = remember { BRAND_LINES.random() }

    IconButton(onClick = { expanded = true }) {
        Icon(Icons.Filled.MoreVert, contentDescription = "Menu profil")
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        DropdownMenuItem(
            text = { Text("Mon profil") },
            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
            onClick = { expanded = false; onMyProfile() }
        )
        DropdownMenuItem(
            text = { Text("Modifier mes informations") },
            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
            onClick = { expanded = false; onEditMyInfo() }
        )
        DropdownMenuItem(
            text = { Text("Changer le mot de passe") },
            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
            onClick = { expanded = false; onChangePassword() }
        )
        if (isControleur) {
            DropdownMenuItem(
                text = { Text("Gérer les livreurs") },
                leadingIcon = { Icon(Icons.Filled.Group, contentDescription = null) },
                onClick = { expanded = false; onManageLivreurs() }
            )
        }
        DropdownMenuItem(
            text = { Text("Mode d'affichage") },
            leadingIcon = { Icon(Icons.Filled.Brightness6, contentDescription = null) },
            onClick = { themeOpen = !themeOpen }
        )
        if (themeOpen) {
            ThemeMode.entries.forEach { mode ->
                DropdownMenuItem(
                    text = { Text(mode.label) },
                    leadingIcon = {
                        RadioButton(selected = currentTheme == mode, onClick = null)
                    },
                    contentPadding = PaddingValues(start = 36.dp, end = 16.dp),
                    onClick = {
                        themeOpen = false
                        expanded = false
                        onSetTheme(mode)
                    }
                )
            }
        }
        HorizontalDivider()
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(
                "Trackora v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                brand,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        HorizontalDivider()
        DropdownMenuItem(
            text = { Text("Déconnexion") },
            leadingIcon = {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
            },
            onClick = { expanded = false; onLogout() }
        )
    }
}
