package vn.unlimit.vpngate.viewmodels

import android.app.Application
import android.util.Log
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.unlimit.vpngate.App
import vn.unlimit.vpngate.api.VPNGateApiService
import vn.unlimit.vpngate.models.VPNGateConnection
import vn.unlimit.vpngate.models.VPNGateConnectionList
import vn.unlimit.vpngate.utils.DataUtil
import java.io.BufferedReader
import java.io.IOException
import java.io.StringReader
import java.util.concurrent.atomic.AtomicBoolean

class ConnectionListViewModel(application: Application) : BaseViewModel(application) {
    companion object {
        const val TAG = "VPNGateViewModel"
        private const val MAX_RETRY_COUNT = 1
    }

    var dataUtil: DataUtil = App.instance!!.dataUtil!!

    val vpnGateConnectionList = MutableLiveData<VPNGateConnectionList>()
    init {
        vpnGateConnectionList.value = dataUtil.connectionsCache
    }
    // Single-flight guard: isLoading.value lags behind postValue(), so it must not
    // be used to prevent overlapping API/DB writes.
    private val isFetching = AtomicBoolean(false)
    var isError: MutableLiveData<Boolean> = MutableLiveData(false)
    private val vpnGateApiService: VPNGateApiService = retrofit.create(VPNGateApiService::class.java)

    private fun getConnectionList(str: String?): VPNGateConnectionList {
        val vpnGateConnectionList = VPNGateConnectionList()
        var br: BufferedReader? = null
        try {
            br = BufferedReader(StringReader(str))
            var line: String
            while ((br.readLine().also { line = it }) != null) {
                if (line.indexOf("*") != 0 && line.indexOf("#") != 0) {
                    val vpnGateConnection = VPNGateConnection.fromCsv(line)
                    if (vpnGateConnection != null) {
                        vpnGateConnectionList.add(vpnGateConnection)
                    }
                }
            }
        } catch (e: java.lang.Exception) {
            e.printStackTrace()
            Log.e(TAG, "Error when get connection list from csv", e)
        } finally {
            if (br != null) {
                try {
                    br.close()
                } catch (e: IOException) {
                    e.printStackTrace()
                }
            }
        }

        return vpnGateConnectionList
    }

    fun getAPIData() {
        if (!isFetching.compareAndSet(false, true)) {
            Log.d(TAG, "Skip getAPIData: another request is in flight")
            return
        }
        viewModelScope.launch {
            try {
                Log.d(TAG, "Start vpnItem from API")
                isLoading.value = true
                isError.value = false
                var connectionList: VPNGateConnectionList? = null
                var retryCount = 0
                while (retryCount <= MAX_RETRY_COUNT) {
                    val version = if (!dataUtil.hasAds()) "pro" else null
                    val url =
                        if (dataUtil.getBooleanSetting(DataUtil.INCLUDE_UDP_SERVER, true)) {
                            FirebaseRemoteConfig.getInstance().getString("vpn_udp_api_v2")
                        } else {
                            dataUtil.baseUrl + "/api/iphone/"
                        }
                    val csvString = vpnGateApiService.getCsvString(url, version)
                    val parsed = getConnectionList(csvString)
                    if (parsed.size() > 0) {
                        connectionList = parsed
                        break
                    }
                    if (retryCount == MAX_RETRY_COUNT) {
                        break
                    }
                    retryCount++
                    dataUtil.setUseAlternativeServer(true)
                    Log.w(TAG, "Empty CSV response, retry with alternative server")
                }

                // An empty response from the API is an upstream failure, not a real
                // "no servers" state. Keep the persisted list/cache intact and let
                // the error UI offer a retry instead of showing a fake empty screen.
                if (connectionList == null || connectionList.size() == 0) {
                    isError.value = true
                    return@launch
                }

                withContext(Dispatchers.IO) {
                    val items = connectionList.toVPNGateItems()
                    App.instance!!.vpnGateItemDao.deleteAll()
                    App.instance!!.vpnGateItemDao.insertAll(*items.toTypedArray())
                    val itemCount = App.instance!!.vpnGateItemDao.count()
                    Log.i(TAG, "Total item: ${items.size}. Total in database: $itemCount")
                    dataUtil.connectionsCache = connectionList
                    // Publish a snapshot loaded from the committed DB rows so UI
                    // observers always read exactly what is persisted on disk.
                    val snapshot =
                        VPNGateConnectionList().fromVPNGateItems(App.instance!!.vpnGateItemDao.getAll())
                    withContext(Dispatchers.Main) {
                        vpnGateConnectionList.value = snapshot
                    }
                }
            } catch (e: Throwable) {
                Log.e(TAG, "Got exception when get connection list", e)
                isError.postValue(true)
            } finally {
                isLoading.value = false
                isFetching.set(false)
            }
        }
    }
}
