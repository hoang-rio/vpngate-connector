package vn.unlimit.vpngate.models

import android.os.Build
import android.os.Parcel
import android.os.Parcelable
import androidx.sqlite.db.SimpleSQLiteQuery
import vn.unlimit.vpngate.App
import vn.unlimit.vpngate.db.VPNGateItemDao
import java.util.Locale

/**
 * Created by dongh on 14/01/2018.
 */
class VPNGateConnectionList : Parcelable {
    @JvmField
    @Volatile
    var filter: Filter? = null
    @Volatile
    var mKeyword: String? = null
    // This instance is shared between ViewModel, Activity, Fragment and Adapter
    // across IO and Main threads; all reads/writes of data must be synchronized.
    private var data: MutableList<VPNGateConnection>?
    private var vpnGateItemDao: VPNGateItemDao? = null
    @Volatile
    private var sortField: String? = null
    @Volatile
    private var sortType: Int? = null

    private fun replaceData(items: List<VPNGateItem>?) {
        val connections = items?.map { VPNGateConnection().fromVPNGateItem(it) } ?: emptyList()
        synchronized(this) {
            data!!.clear()
            data!!.addAll(connections)
        }
    }

    constructor() {
        data = ArrayList()
        vpnGateItemDao = App.instance!!.vpnGateItemDao
    }

    private constructor(`in`: Parcel) {
        data = `in`.createTypedArrayList(VPNGateConnection.CREATOR)
    }

    /**
     * Filter connection by keyword
     *
     * @param inKeyword keyword to filter
     * @return
     */
    fun filter(inKeyword: String): VPNGateConnectionList {
        mKeyword = inKeyword
        replaceData(vpnGateItemDao?.filterAndSort(buildQuery()))
        return this
    }

    private fun getFilterQuery(): String {
        if (mKeyword != null) {
            val keyword = mKeyword!!.lowercase(Locale.getDefault()).replace("'", "''")
            return "countryLong LIKE '%$keyword%' OR hostName LIKE '%$keyword%' OR operator LIKE '%$keyword%' OR ip LIKE '%$keyword%'"
        }
        return ""
    }

    private fun getOrderQuery(): String {
        val field = sortField
        if (field.isNullOrEmpty()) {
            return ""
        }
        val column = when (field) {
            "COUNTRY" -> SortProperty.COUNTRY
            "SPEED" -> SortProperty.SPEED
            "PING" -> SortProperty.PING
            "SCORE" -> SortProperty.SCORE
            "UPTIME" -> SortProperty.UPTIME
            "SESSION" -> SortProperty.SESSION
            else -> field
        }
        if (sortType == ORDER.ASC) {
            return " ORDER BY $column ASC"
        }
        return " ORDER BY $column DESC"
    }

    /**
     * Get ordered list
     *
     * @param property
     * @param type     order type 0 = ASC, 1 = DESC
     * @return
     */
    fun sort(property: String?, type: Int, skipProcessSort: Boolean = false) {
        sortField = property
        sortType = type
        if (skipProcessSort) {
            return
        }
        replaceData(vpnGateItemDao?.filterAndSort(buildQuery()))
    }

    @Synchronized
    fun add(vpnGateConnection: VPNGateConnection) {
        data!!.add(vpnGateConnection)
    }

    @Synchronized
    fun clear() {
        data!!.clear()
    }

    @Synchronized
    fun addAll(list: VPNGateConnectionList) {
        synchronized(list) {
            data!!.addAll(list.data!!)
        }
    }

    @Synchronized
    fun get(index: Int): VPNGateConnection {
        return data!![index]
    }

    @Synchronized
    fun size(): Int {
        return data!!.size
    }

    fun advancedFilter(filter: Filter?): VPNGateConnectionList {
        this.filter = filter
        return advancedFilter()
    }

    private fun getOperator(numberFilterOperator: NumberFilterOperator): String {
        return when (numberFilterOperator) {
            NumberFilterOperator.EQUAL -> "="
            NumberFilterOperator.GREATER -> ">"
            NumberFilterOperator.GREATER_OR_EQUAL -> ">="
            NumberFilterOperator.LESS -> "<"
            NumberFilterOperator.LESS_OR_EQUAL -> "<="
        }
    }

    private fun appendQuery(
        currentQuery: String,
        queryToAppend: String
    ): String {
        var query = currentQuery
        query += "${if (query.isEmpty()) "" else " AND "}$queryToAppend"
        return query
    }

    private fun getWhereQuery(): String {
        var whereQuery = ""
        if (filter?.ping != null) {
            whereQuery = "ping ${getOperator(filter!!.pingFilterOperator)} ${filter!!.ping}"
        }
        if (filter?.speed != null) {
            val speedInMb = filter!!.speed!! * 1024 * 1024
            whereQuery = appendQuery(
                whereQuery,
                "speed ${getOperator(filter!!.speedFilterOperator)} $speedInMb"
            )
        }
        if (filter?.sessionCount != null) {
            whereQuery = appendQuery(
                whereQuery,
                "numVpnSession ${getOperator(filter!!.sessionCountFilterOperator)} ${filter!!.sessionCount}"
            )
        }
        val protocolConditions = mutableListOf<String>()
        if (filter?.isShowTCP == true) protocolConditions.add("tcpPort > 0")
        if (filter?.isShowUDP == true) protocolConditions.add("udpPort > 0")
        if (filter?.isShowSoftEtherTcp == true) protocolConditions.add("seTcpPort > 0")
        if (filter?.isShowSoftEtherUdp == true) protocolConditions.add("seUdpPort > 0")
        if (filter?.isShowL2TP == true && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            protocolConditions.add("isL2TPSupport = 1")
        }
        if (filter?.isShowSSTP == true) protocolConditions.add("isSSTPSupport = 1")
        if (protocolConditions.isNotEmpty()) {
            whereQuery = appendQuery(whereQuery, "(${protocolConditions.joinToString(" OR ")})")
        }
        return whereQuery
    }

    private fun buildQuery(): SimpleSQLiteQuery {
        val selectQuery = "SELECT * FROM vpngateitem"
        var whereQuery = getWhereQuery()
        val filterQuery = getFilterQuery()
        if (filterQuery.isNotEmpty()) {
            whereQuery = if (whereQuery.isNotEmpty()) {
                appendQuery(whereQuery, "($filterQuery)")
            } else {
                filterQuery
            }
        }
        val orderQuery = getOrderQuery()
        if (whereQuery.isNotEmpty()) {
            return SimpleSQLiteQuery("$selectQuery WHERE $whereQuery$orderQuery")
        }
        return SimpleSQLiteQuery("$selectQuery$orderQuery")
    }

    fun advancedFilter(): VPNGateConnectionList {
        replaceData(vpnGateItemDao?.filterAndSort(buildQuery()))
        return this
    }

    override fun describeContents(): Int {
        return 0
    }

    @Synchronized
    override fun writeToParcel(out: Parcel, flags: Int) {
        out.writeTypedList(data)
    }

    @Synchronized
    fun toVPNGateItems(): List<VPNGateItem> {
        val vpnGateItems = ArrayList<VPNGateItem>()
        data?.forEach {
            vpnGateItems.add(
                it.toVPNGateItem()
            )
        }
        return vpnGateItems
    }

    @Synchronized
    fun fromVPNGateItems(vpnGateItems: List<VPNGateItem>): VPNGateConnectionList {
        data?.clear()
        vpnGateItems.forEach {
            data?.add(VPNGateConnection().fromVPNGateItem(it))
        }
        return this
    }

    enum class NumberFilterOperator {
        EQUAL,
        GREATER,
        GREATER_OR_EQUAL,
        LESS,
        LESS_OR_EQUAL
    }

    class Filter {
        var isShowTCP: Boolean = true
        var isShowUDP: Boolean = true
        var isShowL2TP: Boolean = true
        var isShowSSTP: Boolean = true
        var isShowSoftEtherTcp: Boolean = true
        var isShowSoftEtherUdp: Boolean = true
        var ping: Int? = null
        var pingFilterOperator: NumberFilterOperator = NumberFilterOperator.LESS_OR_EQUAL
        var speed: Int? = null
        var speedFilterOperator: NumberFilterOperator = NumberFilterOperator.GREATER_OR_EQUAL
        var sessionCount: Int? = null
        var sessionCountFilterOperator: NumberFilterOperator = NumberFilterOperator.LESS_OR_EQUAL
    }

    object ORDER {
        const val ASC: Int = 0
        const val DESC: Int = 1
    }

    object SortProperty {
        const val COUNTRY: String = "countryShort"
        const val SPEED: String = "speed"
        const val PING: String = "ping"
        const val SCORE: String = "score"
        const val UPTIME: String = "uptime"
        const val SESSION: String = "numVpnSession"
    }


    companion object CREATOR : Parcelable.Creator<VPNGateConnectionList> {
        override fun createFromParcel(`in`: Parcel): VPNGateConnectionList {
            return VPNGateConnectionList(`in`)
        }

        override fun newArray(size: Int): Array<VPNGateConnectionList?> {
            return arrayOfNulls(size)
        }
    }
}
