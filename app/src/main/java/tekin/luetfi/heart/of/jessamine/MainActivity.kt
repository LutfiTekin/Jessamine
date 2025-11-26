package tekin.luetfi.heart.of.jessamine

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import tekin.luetfi.heart.of.jessamine.common.data.model.Place
import tekin.luetfi.heart.of.jessamine.common.di.ShortRangeRadioPermissionFlow
import tekin.luetfi.heart.of.jessamine.common.di.LocationPermissionFlow
import tekin.luetfi.heart.of.jessamine.common.ui.LocalConnectivityMonitor
import tekin.luetfi.heart.of.jessamine.common.ui.viewmodel.EchoesViewModel
import tekin.luetfi.heart.of.jessamine.common.util.ConnectivityMonitor
import tekin.luetfi.heart.of.jessamine.common.util.PERMISSION_REQUEST_CODE
import tekin.luetfi.heart.of.jessamine.ui.screen.EchoesScreen
import tekin.luetfi.heart.of.jessamine.ui.screen.TrialsScreen
import tekin.luetfi.heart.of.jessamine.ui.theme.JessamineTheme
import tekin.luetfi.simple.map.ui.DynamicBackground
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {


    @Inject
    @LocationPermissionFlow
    lateinit var locationPermission: MutableStateFlow<Boolean>

    @Inject
    @ShortRangeRadioPermissionFlow
    lateinit var shortRangeRadioPermission: MutableStateFlow<Boolean>


    @Inject
    lateinit var connectivityMonitor: ConnectivityMonitor


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        applyFeatures()

        setContent {
            JessamineTheme {
                val hasPermission by locationPermission.collectAsStateWithLifecycle()
                val echoesViewModel: EchoesViewModel = hiltViewModel()
                val currentPlace: Place? by echoesViewModel.currentPlace
                    .collectAsStateWithLifecycle(Place.zero())
                CompositionLocalProvider(LocalConnectivityMonitor provides connectivityMonitor) {
                    DynamicBackground(
                        modifier = Modifier,
                        hasLocationPermission = hasPermission,
                        focusedCoordinates = currentPlace?.coordinates
                    )
                    if (quizMode)
                        TrialsScreen(modifier = Modifier.fillMaxSize())
                    else
                        EchoesScreen(modifier = Modifier.fillMaxSize())
                }
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (quizMode){
            this.finishAffinity()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
        deviceId: Int
    ) {
        if (requestCode == PERMISSION_REQUEST_CODE) {
            // Track individual grants
            var locationGranted = false
            var uwbGranted = false
            var scanGranted = false
            var connectGranted = false

            permissions.forEachIndexed { index, permission ->
                val granted = grantResults.getOrNull(index) == PackageManager.PERMISSION_GRANTED
                when (permission) {
                    Manifest.permission.ACCESS_FINE_LOCATION -> locationGranted = granted
                    Manifest.permission.UWB_RANGING -> uwbGranted = granted
                    Manifest.permission.BLUETOOTH_SCAN -> scanGranted = granted
                    Manifest.permission.BLUETOOTH_CONNECT -> connectGranted = granted
                }
            }

            // Update your state holders
            locationPermission.value = locationGranted
            shortRangeRadioPermission.value = uwbGranted
                    && scanGranted
                    && connectGranted
                    && locationGranted

            if (locationGranted)
                applyFeatures()
        }


        super.onRequestPermissionsResult(requestCode, permissions, grantResults, deviceId)
    }

}
