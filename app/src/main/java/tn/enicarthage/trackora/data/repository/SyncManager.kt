package tn.enicarthage.trackora.data.repository

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import tn.enicarthage.trackora.data.remote.NetworkMonitor
import tn.enicarthage.trackora.util.Constants

class SyncManager(
    private val livraisonRepository: LivraisonRepository,
    private val networkMonitor: NetworkMonitor,
    private val session: UserSession
) {
    private val _syncing = MutableStateFlow(false)
    val syncing: StateFlow<Boolean> = _syncing.asStateFlow()

    private val _events = MutableSharedFlow<SyncEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<SyncEvent> = _events.asSharedFlow()

    private var periodicJob: Job? = null
    private var connectivityJob: Job? = null

    fun start(scope: CoroutineScope) {
        stop()
        connectivityJob = scope.launch(Dispatchers.IO) {
            networkMonitor.online().collectLatest { online ->
                if (online) {
                    runSync(replayPending = true)
                }
            }
        }
        periodicJob = scope.launch(Dispatchers.IO) {
            while (true) {
                delay(Constants.SYNC_INTERVAL_MS)
                if (networkMonitor.isOnline()) runSync(replayPending = true)
            }
        }
    }

    fun stop() {
        periodicJob?.cancel(); periodicJob = null
        connectivityJob?.cancel(); connectivityJob = null
    }

    suspend fun runSync(replayPending: Boolean = true) {
        val livreurId = session.current?.idpers ?: return
        if (session.current?.codeposte != Constants.POSTE_LIVREUR) return
        _syncing.value = true
        try {
            if (replayPending) {
                val pushed = livraisonRepository.pushPendingUpdates()
                if (pushed > 0) _events.tryEmit(SyncEvent.Synced(pushed))
            }
            livraisonRepository.syncToRoom(livreurId)
        } catch (e: Exception) {
            _events.tryEmit(SyncEvent.Error(e.message ?: "Erreur de synchronisation"))
        } finally {
            _syncing.value = false
        }
    }
}

sealed class SyncEvent {
    data class Synced(val count: Int) : SyncEvent()
    data class Error(val message: String) : SyncEvent()
}
