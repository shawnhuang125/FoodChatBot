package com.example.ksuapp.Network

import android.content.Context
import coil.imageLoader
import coil.request.ImageRequest
import com.example.ksuapp.AppLog
import com.example.ksuapp.Store_Data.StoreDataManager
import com.example.ksuapp.Store_Data.StoreDetailData
import okhttp3.*
import org.json.JSONObject
import java.io.IOException

object HttpClient {

    private const val MODULE = "Http"
    private val client = OkHttpClient()
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun send(url: String) {
        val request = Request.Builder().url(url).get().build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                AppLog.e("Http: 請求失敗 ($url) | 錯誤：${e.message}", e, MODULE)
            }

            override fun onResponse(call: Call, response: Response) {
                val body = response.body?.string() ?: ""

                try {
                    val json = JSONObject(body)
                    if (json.optString("status") == "success") {
                        val dataObj = json.getJSONObject("data")
                        
                        // 🚀 將原始資料格式化為漂亮的縮排 JSON 並印出
                        val prettyJson = dataObj.toString(4)
                        AppLog.i("========== [HTTP 店家詳細資料 JSON] ==========", MODULE)
                        AppLog.i(prettyJson, MODULE)
                        AppLog.i("============================================", MODULE)

                        val detail = parseStoreDetail(dataObj)
                        AppLog.i("資料內容：Store(id=${detail.id}, name=${detail.name}) | 傳送到 StoreDataManager", MODULE)
                        StoreDataManager.upsertDetail(detail)
                        
                        // 🚀 執行圖片預處理：在背景下載該店家的所有圖片
                        appContext?.let { context ->
                            detail.photos.forEach { imageUrl ->
                                val request = ImageRequest.Builder(context)
                                    .data(imageUrl)
                                    .build()
                                context.imageLoader.enqueue(request)
                            }
                        }
                    }
                } catch (e: Exception) {
                    AppLog.e("Http: 解析失敗", e, MODULE)
                }
            }
        })
    }

    private fun parseStoreDetail(json: JSONObject): StoreDetailData {
        val openingMap = mutableMapOf<String, String>()
        val openingJson = json.optJSONObject("opening_hours")
        openingJson?.keys()?.forEach { openingMap[it] = openingJson.getString(it) }

        val photosArr = json.optJSONArray("photos")
        val photosList = if (photosArr != null) List(photosArr.length()) { photosArr.getString(it) } else emptyList()

        val facilityArr = json.optJSONArray("facility_tags")
        val facilityList = if (facilityArr != null) List(facilityArr.length()) { facilityArr.getString(it) } else emptyList()

        val attributesArr = json.optJSONArray("attributes_tags")
        val attributesList = if (attributesArr != null) List(attributesArr.length()) { attributesArr.getString(it) } else emptyList()

        return StoreDetailData(
            id = json.optInt("id", 0),
            name = json.optString("name", "未知店家"),
            address = json.optString("address", "地址不詳"),
            phone = json.optString("phone", "電話不詳"),
            rating = json.optDouble("rating", 0.0),
            website = json.optString("website", ""),
            distance = json.optString("distance", ""),
            facility_tags = facilityList,
            attributes_tags = attributesList,
            merchant_categories = json.optString("merchant_category", json.optString("merchant_categories", "")),
            opening_hours = openingMap,
            map_url = json.optString("map_url", ""),
            photos = photosList,
            price_level = json.optString("price_level", json.optString("price", ""))
        )
    }
}

fun buildHttpRequestUrls(lat: Double, lng: Double, overridePidList: List<String>? = null): List<String> {
    val sid = SocketClient.getSid() ?: return emptyList()
    val pidlist = overridePidList ?: SocketClient.getPid() ?: return emptyList()
    val actualLat = if (lat == 0.0) 22.996 else lat
    val actualLng = if (lng == 0.0) 120.258 else lng
    val formattedLat = String.format(java.util.Locale.US, "%.7f", actualLat)
    val formattedLng = String.format(java.util.Locale.US, "%.7f", actualLng)

    return pidlist.map { pid ->
        "${SocketClient.IP}/get_place_info/$pid?sid=$sid&user_lat=$formattedLat&user_lng=$formattedLng"
    }
}
