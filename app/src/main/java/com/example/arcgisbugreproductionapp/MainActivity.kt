package com.example.arcgisbugreproductionapp

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.esri.arcgisruntime.ArcGISRuntimeEnvironment
import com.esri.arcgisruntime.loadable.LoadStatus
import com.esri.arcgisruntime.mapping.ArcGISMap
import com.esri.arcgisruntime.mapping.BasemapStyle
import com.esri.arcgisruntime.mapping.Viewpoint
import com.esri.arcgisruntime.mapping.view.MapView
import com.esri.arcgisruntime.portal.Portal
import com.esri.arcgisruntime.portal.PortalItem
import com.esri.arcgisruntime.security.UserCredential
import com.example.arcgisbugreproductionapp.ui.theme.ArcGISBugReproductionAppTheme
import java.util.concurrent.ExecutionException

class MainActivity : ComponentActivity() {

    // Set this to false for a case where it works.
    private var isFailing: Boolean = true
    private var mapView: MapView? = null
    private var url: String = ""
    private var itemId: String = ""
    private var loginRequired: Boolean = false
    private var username: String = ""
    private var password: String = ""


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ArcGISBugReproductionAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // Display the ArcGIS Map
                    ArcGISMapComposable(
                        onMapViewCreated = { createdMapView ->
                            mapView = createdMapView
                            mapView?.setViewpoint(Viewpoint(34.0270, -118.8050, 72000.0))
                            setCredentials()
                            setupMap()
                        }
                    )
                }
            }
        }
    }

    // Lifecycle methods now safely check if mapView is not null.
    override fun onPause() {
        mapView?.pause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        mapView?.resume()
    }

    override fun onDestroy() {
        mapView?.dispose()
        super.onDestroy()
    }

    private fun setupMap() {
        val portal = createPortal()
        val portalItem = PortalItem(portal, itemId)
        Log.d("Setup", "### mapView: $mapView")
        mapView?.map = ArcGISMap(portalItem)

    }

    private fun createPortal(
    ): Portal {

        val portal = Portal(url, loginRequired)

        if (loginRequired) {
            // Only pass credentials if they are not empty
            portal.credential = UserCredential(username, password)
        }


        portal.addDoneLoadingListener {
            if (portal.loadStatus == LoadStatus.FAILED_TO_LOAD) {
                if (portal.loadError.cause != null) {
                    Log.e("ERROR", portal.loadError.cause!!.message!!)
                    return@addDoneLoadingListener
                }
                Log.e("ERROR", portal.loadError.message!!)
                return@addDoneLoadingListener
            }

            if (loginRequired) {
                // Only fetch license info if credentials are not empty
                val licenseFuture = portal.fetchLicenseInfoAsync()
                licenseFuture.addDoneListener {
                    try {
                        val licenseInfo = licenseFuture.get()
                        ArcGISRuntimeEnvironment.setLicense(licenseInfo)
                    } catch (ex: InterruptedException) {
                        Log.e("ERROR", ex.message!!)
                    } catch (ex: ExecutionException) {
                        Log.e("ERROR", ex.message!!)
                    }
                }
            }
        }
        portal.loadAsync()

        return portal
    }

    private fun setCredentials() {
        if (isFailing) {
            url = "https://cypsol.maps.arcgis.com"
            itemId = "b7c4b33f094140c18522df1c233ad184"
            loginRequired = true
            username = "arcgis_test_user"
            password = "P@ssw0rd123"
        } else {
            url = "https://learngis.maps.arcgis.com"
            itemId = "3476f0e5637c481b89eafd18b6620c79"
            loginRequired = false
        }
    }
}

@Composable
fun ArcGISMapComposable(modifier: Modifier = Modifier, onMapViewCreated: (MapView) -> Unit) {
    // The AndroidView composable is the bridge to the classic View system.
    AndroidView(
        // The factory lambda is called to create the View.
        // It runs only once during the initial composition.
        factory = { context ->
            // Create a MapView instance
            MapView(context).apply {
                // Set up the map with a basemap
                map = ArcGISMap(BasemapStyle.ARCGIS_TOPOGRAPHIC)
                // Assign the created view to the activity's property
                onMapViewCreated(this)
            }
        },
        // The modifier is applied to the layout that holds the View.
        modifier = Modifier.fillMaxSize()
    )
}
