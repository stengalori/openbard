package ch.openbard.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import ch.openbard.app.redux.AppState
import ch.openbard.app.redux.PersistState
import ch.openbard.app.redux.reducers.PermissionsReducer
import ch.openbard.app.redux.sagas.SongsFinderSaga
import ch.openbard.app.stats.StatsRepository
import ch.openbard.app.ui.LocalMediaPlayer
import ch.openbard.app.ui.LocalStatsRepository
import ch.openbard.app.ui.navigation.AppNavigation
import ch.openbard.app.ui.theme.OpenBardTheme
import ch.smoca.redux.Store

class MainActivity : ComponentActivity() {
    private lateinit var store: Store<AppState>

    private val canReadAudio: Boolean
        get() =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_MEDIA_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            store.dispatch(PermissionsReducer.PermissionsAction.UpdateReadMediaAudio(granted))
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val application = application as MainApplication
        store = application.store

        enableEdgeToEdge()
        setContent {
            val state by store.stateObservable.collectAsState()
            val mediaPlayer by application.playerSaga.player.collectAsState()

            LaunchedEffect(state.permissions.canReadMediaAudio) {
                if (state.permissions.canReadMediaAudio) {
                    store.dispatch(SongsFinderSaga.SongsFinderAction.Query)
                } else {
                    requestAudioPermission()
                }
            }

            OpenBardTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    CompositionLocalProvider(
                        LocalMediaPlayer provides mediaPlayer,
                        LocalStatsRepository provides StatsRepository.system(),
                    ) {
                        AppNavigation(
                            state = state,
                            dispatch = store::dispatch,
                            onRequestPermission = ::requestAudioPermission,
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        store.dispatch(PermissionsReducer.PermissionsAction.UpdateReadMediaAudio(canReadAudio))
    }

    override fun onStop() {
        super.onStop()
        store.dispatch(PersistState(reason = PersistState.Reason.AppPause))
    }

    private fun requestAudioPermission() {
        permissionLauncher.launch(Manifest.permission.READ_MEDIA_AUDIO)
    }
}
