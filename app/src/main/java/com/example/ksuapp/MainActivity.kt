package com.example.ksuapp

import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.lifecycle.ViewModelProvider
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import coil.imageLoader
import com.example.ksuapp.ChatPage.ChatPage
import com.example.ksuapp.ChatPage.ChatViewModel
import com.example.ksuapp.Network.HttpClient
import com.example.ksuapp.Network.SocketClient
import com.example.ksuapp.Network.buildHttpRequestUrls
import com.example.ksuapp.Store_Data.StoreDataManager
import com.example.ksuapp.Store_Data.StoreDetail
import com.example.ksuapp.Store_Data.toStoreDetail
import com.example.ksuapp.ui.theme.KSUAPPTheme
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import android.os.Build

class MainActivity : AppCompatActivity() {

    private lateinit var viewModel: ChatViewModel

    private val permissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineLocation = permissions.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false)
        val coarseLocation = permissions.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false)

        if (fineLocation || coarseLocation) {
            LocationHelper.startListening(this)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 🚀 第 0 毫秒同步啟動：若先前已獲授權，立即啟動 GPS 監聽並同步讀取系統快取定位 (0~10ms)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            LocationHelper.startListening(this)
        }
        
        HttpClient.init(this)

        viewModel = ViewModelProvider(this)[ChatViewModel::class.java]

        enableEdgeToEdge()

        // 啟動時請求權限 (定位)
        val permissions = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        permissionRequest.launch(permissions.toTypedArray())

        // 🚀 監聽 StoreDataManager 的資料更新 (方案 A：背景 HTTP 回傳後自動連動 UI)
        StoreDataManager.onDetailUpdated = { detail ->
            runOnUiThread {
                if (viewModel.showDetail && viewModel.selectedStore?.pid == detail.id.toString()) {
                    viewModel.selectedStore = detail.toStoreDetail(viewModel.selectedStore?.summary ?: "")
                }
            }
        }

        handleIntent(intent)

        setContent {
            KSUAPPTheme {
                ChatPage(viewModel = viewModel)
            }
        }
    }

    @OptIn(coil.annotation.ExperimentalCoilApi::class)
    override fun onDestroy() {
        super.onDestroy()
        // 🚀 當 App 關閉/滑掉時，自動清除所有圖片快取
        imageLoader.diskCache?.clear()
        imageLoader.memoryCache?.clear()
        com.example.ksuapp.AppLog.i("系統：已清除快閃記憶體內的圖片快取", "MainActivity")
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val uri = intent?.data ?: return
        // 判斷是否為分享連結 (https://gastrobot.com/share 或 gastrobot://share，並相容舊版 ksuapp)
        if ((uri.scheme == "https" && (uri.host == "gastrobot.com" || uri.host == "ksuapp.com") && uri.path == "/share") ||
            ((uri.scheme == "gastrobot" || uri.scheme == "ksuapp") && uri.host == "share")) {
            
            val pid = uri.getQueryParameter("pid") ?: return
            val name = uri.getQueryParameter("name") ?: "未知店家"

            // 檢查是否有快取資料
            val detail = StoreDataManager.findDetailById(pid)
            if (detail != null) {
                viewModel.selectedStore = detail.toStoreDetail()
            } else {
                // 沒快取則建立一個空殼並等待 Socket 連線成功取得 sid 後才發送 HTTP 請求
                viewModel.selectedStore = StoreDetail(
                    pid = pid, name = name, rating = 0.0, photos = emptyList(),
                    summary = "正在從連結載入店家詳細資訊...", description = "",
                    address = "", phone = "", openingHours = emptyMap(),
                    facilityTags = emptyList(), distance = "", website = "",
                    map_url = "", attributesTags = emptyList()
                )
                val sendFetchRequest = {
                    buildHttpRequestUrls(LocationHelper.currentLat, LocationHelper.currentLng, listOf(pid))
                        .forEach { HttpClient.send(it) }
                }
                if (SocketClient.getSid() != null) {
                    sendFetchRequest()
                } else {
                    SocketClient.onConnectListener = {
                        sendFetchRequest()
                    }
                }
            }
            viewModel.showDetail = true
        }
    }
}
