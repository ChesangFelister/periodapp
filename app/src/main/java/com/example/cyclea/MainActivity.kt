package com.example.cyclea

import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewModelScope
import com.example.cyclea.data.prefs.AppSettings
import com.example.cyclea.data.prefs.SettingsRepository
import com.example.cyclea.system.AppLock
import com.example.cyclea.system.LockState
import com.example.cyclea.ui.lock.LockScreen
import com.example.cyclea.ui.navigation.AppRoot
import com.example.cyclea.ui.theme.SoftTheme
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    repo: SettingsRepository,
    val lockState: LockState,
) : ViewModel() {
    /** null until settings have loaded from disk. */
    val settings: StateFlow<AppSettings?> = repo.settings
        .map { it as AppSettings? }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
}

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    private val vm: MainViewModel by viewModels()
    private var promptShowing = false
    private var stoppedAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Hide content in the recents screen and block screenshots (user-toggleable).
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.settings.filterNotNull().collect {
                    if (it.secureScreen) window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
                    else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
        }

        setContent {
            SoftTheme {
                val settings by vm.settings.collectAsStateWithLifecycle()
                val unlocked by vm.lockState.unlocked.collectAsStateWithLifecycle()
                val s = settings
                when {
                    s == null -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                    s.lockEnabled && !unlocked -> {
                        LockScreen(onUnlock = ::authenticate)
                        LaunchedEffect(Unit) { authenticate() }
                    }
                    else -> AppRoot()
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (stoppedAt != 0L && SystemClock.elapsedRealtime() - stoppedAt > AppLock.TIMEOUT_MS) {
            vm.lockState.lock()
        }
    }

    override fun onStop() {
        stoppedAt = SystemClock.elapsedRealtime()
        super.onStop()
    }

    private fun authenticate() {
        if (promptShowing) return
        if (!AppLock.isAvailable(this)) {
            // No screen lock on the device: don't lock the user out of their own data.
            vm.lockState.unlock()
            return
        }
        promptShowing = true
        AppLock.prompt(this, onSuccess = { vm.lockState.unlock() }, onDone = { promptShowing = false })
    }
}
