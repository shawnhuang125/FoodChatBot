package com.example.ksuapp.FavoritePage

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ksuapp.AppLog
import com.example.ksuapp.Database.*
import com.example.ksuapp.LocationHelper
import com.example.ksuapp.Network.HttpClient
import com.example.ksuapp.Network.SocketClient
import com.example.ksuapp.Network.buildHttpRequestUrls
import com.example.ksuapp.Store_Data.StoreDataManager
import com.example.ksuapp.Store_Data.StoreDetail
import com.example.ksuapp.Store_Data.toStoreDetail
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import android.app.Application
import androidx.lifecycle.AndroidViewModel

class FavoriteViewModel(application: Application) : AndroidViewModel(application) {

    private val MODULE = "FavoritePage"
    private val dao = GastroBotDatabase.getDatabase(application).favoriteDao()

    init {
        StoreDataManager.addOnDetailUpdatedListener { detail ->
            if (showDetail && selectedStore?.pid == detail.id.toString()) {
                selectedStore = detail.toStoreDetail(summary = selectedStore?.summary ?: detail.name)
            }
        }
    }

    val folders: StateFlow<List<FolderWithStores>> = dao
        .getAllFoldersWithStores()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    var showDetail by mutableStateOf(false)
    var selectedStore by mutableStateOf<StoreDetail?>(null)
    var showDialog by mutableStateOf(false)
    var isDraggingStore by mutableStateOf(false) // 🚀 全域追蹤是否正在拖曳店家卡片，防止誤觸資料夾刪除按鈕
    
    // 🔍 搜尋相關狀態
    var isSearchMode by mutableStateOf(false)
    var searchQuery by mutableStateOf("")

    val searchResults = derivedStateOf {
        if (searchQuery.isBlank()) return@derivedStateOf emptyList<FavoriteStore>()
        folders.value.flatMap { it.stores }.filter { 
            it.name.contains(searchQuery, ignoreCase = true) 
        }
    }

    // 資料夾建立狀態
    var newFolderName by mutableStateOf("")
    var selectedIconName by mutableStateOf("Folder")
    var selectedColorHex by mutableStateOf("#66BB6A")
    
    val expandedStates = mutableStateMapOf<String, Boolean>()
    val hoveringFolders = mutableStateMapOf<Int, Boolean>()

    fun toggleFolder(folderName: String) {
        expandedStates[folderName] = !(expandedStates[folderName] ?: true)
    }

    fun setFolderHovering(folderId: Int, isHovering: Boolean) {
        hoveringFolders[folderId] = isHovering
    }

    fun createFolder() {
        if (newFolderName.isNotBlank()) {
            val name = newFolderName
            val icon = selectedIconName
            val color = selectedColorHex
            viewModelScope.launch {
                FavoriteManager.createFolder(getApplication(), name, icon, color)
                resetDialogState()
                showDialog = false
            }
        }
    }

    fun resetDialogState() {
        newFolderName = ""
        selectedIconName = "Folder"
        selectedColorHex = "#66BB6A"
    }

    fun removeFolder(folder: FavoriteFolder) {
        viewModelScope.launch {
            dao.deleteFolder(folder)
            AppLog.i("資料庫：刪除收藏資料夾 (${folder.name})", MODULE)
        }
    }

    fun moveStore(pid: String, toFolderId: Int) {
        viewModelScope.launch {
            dao.moveStore(pid, toFolderId)
            AppLog.i("資料庫：移動店家($pid) ---> 目標ID($toFolderId)", MODULE)
        }
    }

    fun loadStoreDetail(pid: String, name: String) {
        val detail = StoreDataManager.findDetailById(pid)
        if (detail != null) {
            selectedStore = detail.toStoreDetail(summary = name)
            showDetail = true
        } else {
            selectedStore = StoreDetail(
                pid = pid, name = name, rating = 0.0, photos = emptyList(),
                summary = "正在從資料庫載入店家詳細資訊...", description = "",
                address = "", phone = "", openingHours = emptyMap(),
                facilityTags = emptyList(), distance = "", website = "",
                map_url = "", attributesTags = emptyList()
            )
            showDetail = true
            val sendFetchRequest = {
                val urls = buildHttpRequestUrls(LocationHelper.currentLat, LocationHelper.currentLng, listOf(pid))
                urls.forEach { HttpClient.send(it) }
            }
            if (SocketClient.getSid() != null) {
                sendFetchRequest()
            } else {
                SocketClient.onConnectListener = {
                    sendFetchRequest()
                }
            }
        }
    }
}
