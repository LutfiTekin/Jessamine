package tekin.luetfi.heart.of.jessamine

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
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
        val bluetoothAdapter: BluetoothAdapter? = BluetoothAdapter.getDefaultAdapter()
        val bluetoothLeScanner: BluetoothLeScanner? = bluetoothAdapter?.bluetoothLeScanner
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        //bluetoothLeScanner?.startScan(null, settings, leScanCallback)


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

    private var nearestDevice: BluetoothDevice? = null
    private var nearestRssi: Int = Int.MIN_VALUE

    private val leScanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device
            val name = result.scanRecord?.deviceName ?: device.name ?: "Unknown"
            val address = device.address
            val rssi = result.rssi

            // Update nearest device if stronger signal
            if (rssi > nearestRssi) {
                nearestRssi = rssi
                nearestDevice = device

                Toast.makeText(
                    this@MainActivity,
                    "Nearest so far: $name [$address], RSSI: $rssi",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        override fun onBatchScanResults(results: MutableList<ScanResult>) {
            results.forEach { result ->
                val device = result.device
                val name = result.scanRecord?.deviceName ?: device.name ?: "Unknown"
                val address = device.address
                val rssi = result.rssi

                if (rssi > nearestRssi) {
                    nearestRssi = rssi
                    nearestDevice = device

                    Toast.makeText(
                        this@MainActivity,
                        "Nearest so far (batch): $name [$address], RSSI: $rssi",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        override fun onScanFailed(errorCode: Int) {
            Toast.makeText(
                this@MainActivity,
                "Scan failed with error: $errorCode",
                Toast.LENGTH_LONG
            ).show()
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
