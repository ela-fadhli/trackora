package tn.enicarthage.trackora.ui.screens.livreur

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import tn.enicarthage.trackora.data.model.EtatLivraison
import tn.enicarthage.trackora.ui.components.EmptyState
import tn.enicarthage.trackora.ui.components.LivraisonCard
import tn.enicarthage.trackora.ui.components.OfflineBanner
import tn.enicarthage.trackora.ui.components.ReasonPickerSheet
import tn.enicarthage.trackora.ui.components.SwipeableLivraisonCard
import tn.enicarthage.trackora.ui.viewmodel.MaTourneeViewModel
import tn.enicarthage.trackora.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaTourneeScreen(
    onOpenDelivery: (String) -> Unit,
    onOpenUrgentChat: () -> Unit,
    onOpenAbout: () -> Unit,
    viewModel: MaTourneeViewModel = viewModel(factory = MaTourneeViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var pendingReasonFor by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(state.toast) {
        state.toast?.let {
            snackbar.showSnackbar(it)
            viewModel.consumeToast()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ma tournée — ${DateUtils.formatDisplay(DateUtils.today())}") },
                actions = {
                    IconButton(onClick = onOpenAbout) {
                        Icon(Icons.Filled.Info, contentDescription = "À propos")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onOpenUrgentChat,
                icon = { Icon(Icons.Filled.WarningAmber, contentDescription = null) },
                text = { Text("Message urgent") },
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding: PaddingValues ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!state.isOnline) {
                OfflineBanner(pendingCount = state.pendingCount)
            }
            PullToRefreshBox(
                isRefreshing = state.syncing,
                onRefresh = viewModel::refresh,
                modifier = Modifier.fillMaxSize()
            ) {
                if (state.rows.isEmpty() && !state.loading) {
                    EmptyState(
                        icon = Icons.AutoMirrored.Filled.Assignment,
                        title = "Aucune livraison aujourd'hui",
                        subtitle = "Where delivery meets visibility."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.rows, key = { it.livraison.nocde }) { row ->
                            SwipeableLivraisonCard(
                                key = row.livraison.nocde,
                                onSwipeLivree = { viewModel.quickMarkLivree(row.livraison.nocde) },
                                onSwipeFailed = { pendingReasonFor = row.livraison.nocde }
                            ) {
                                LivraisonCard(
                                    livraison = row.livraison,
                                    livreurName = "",
                                    clientName = row.clientName,
                                    clientCity = row.clientCity,
                                    montantTotal = null,
                                    showOrdre = true,
                                    onClick = { onOpenDelivery(row.livraison.nocde) }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (pendingReasonFor != null) {
            ReasonPickerSheet(
                onConfirm = { reason ->
                    viewModel.markFailed(pendingReasonFor!!, EtatLivraison.NON_LIVREE, reason)
                    pendingReasonFor = null
                },
                onDismiss = { pendingReasonFor = null }
            )
        }
    }
}
