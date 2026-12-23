package com.example.ksuapp.ChatPage

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import com.example.ksuapp.AppLog
import com.example.ksuapp.Network.HttpClient
import com.example.ksuapp.Network.SocketClient
import com.example.ksuapp.Network.buildHttpRequestUrls
import com.example.ksuapp.Network.buildSocketRequest
import com.example.ksuapp.Store_Data.StoreDataManager
import com.example.ksuapp.Store_Data.StoreDetail
import com.example.ksuapp.Store_Data.parseStoreCardData
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority

import com.example.ksuapp.LocationHelper
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay

class ChatViewModel(application: Application) : AndroidViewModel(application) {

    private val MODULE = "ChatPage"

    var currentScreen by mutableIntStateOf(0)
    var inputText by mutableStateOf("")
    val messages = mutableStateListOf<ChatMessage>()
    var isChatDone by mutableStateOf(true)
    var httpSent by mutableStateOf(false)
    var connectionStatus by mutableStateOf("")
    
    var showMenu by mutableStateOf(false)
    var showDetail by mutableStateOf(false)
    var selectedStore by mutableStateOf<StoreDetail?>(null)
    
    // 🚀 推薦標籤狀態
    var recommendedTags = mutableStateListOf<String>()
    var isRecommendationDismissed by mutableStateOf(false)

    init {
        setupSocketListener()
        SocketClient.WebSocket_Connect()
        loadRecommendedTags()
    }

    /**
     * 載入 14 天內最常點擊的標籤 (委派至 Top3FoodTag 引擎)
     */
    fun loadRecommendedTags() {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val result = Top3FoodTag.getRecommendedTags(context)
            recommendedTags.clear()
            recommendedTags.addAll(result)
        }
    }

    /**
     * 紀錄興趣標籤 (委派至 Top3FoodTag 引擎)
     */
    fun recordInterests(tags: List<String>) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            Top3FoodTag.recordInterests(context, tags)
        }
    }

    /**
     * 處理推薦標籤點擊：UI 顯示簡潔，後端傳送完整指令
     */
    fun sendRecommendedQuery(tag: String) {
        val displayMessage = tag
        val socketCommand = "推薦我附近的$tag"

        // 標籤永久隱藏
        isRecommendationDismissed = true

        // 重置狀態
        httpSent = false
        assistantBuffer = ""
        StoreDataManager.resetSummary()

        // 1. UI 顯示 (僅顯示標籤)
        messages.add(ChatMessage(role = "user", message = listOf(text(displayMessage))))
        
        // 2. 準備助理回應位
        isChatDone = false
        messages.add(ChatMessage(role = "assistant", message = emptyList()))

        // 3. 傳送完整指令給 Socket
        sendToSocket(socketCommand)
    }

    private var assistantBuffer = "" // 🚀 用於存放當前助理訊息的原始流字串
    private var lastStatusTime = 0L

    private fun setupSocketListener() {
        SocketClient.onStatusChanged = { rawStatus ->
            val targetText = when (rawStatus) {
                "" -> "連線成功"
                "連線中...", "連線中斷", "嘗試重新建立連線" -> "重新連線...."
                else -> rawStatus
            }
            
            viewModelScope.launch {
                // 🚀 至少顯示 1s 邏輯
                val now = System.currentTimeMillis()
                val elapsed = now - lastStatusTime
                if (elapsed < 1000) {
                    delay(1000 - elapsed)
                }
                
                connectionStatus = targetText
                lastStatusTime = System.currentTimeMillis()
                
                // 如果是「連線成功」，停 1.5 秒後消失
                if (targetText == "連線成功") {
                    delay(1500)
                    if (connectionStatus == "連線成功") {
                        connectionStatus = ""
                    }
                }
            }
        }
        SocketClient.onMessageReceived = { data ->
            val lastIndex = messages.lastIndex
            if (lastIndex >= 0 && messages[lastIndex].role == "assistant") {
                processAssistantMessage(data.text, lastIndex)
            }

            val pidList = SocketClient.getPid()
            if (!httpSent && !pidList.isNullOrEmpty()) {
                httpSent = true
                if (lastIndex >= 0 && messages[lastIndex].role == "assistant") {
                    messages[lastIndex] = messages[lastIndex].copy(pids = pidList)
                }
                buildHttpRequestUrls(LocationHelper.currentLat, LocationHelper.currentLng).forEach { HttpClient.send(it) }
            }

            if (data.done) {
                isChatDone = true
            }
        }
    }

    private fun processAssistantMessage(newText: String, index: Int) {
        assistantBuffer += newText
        
        val segments = mutableListOf<MessageSegment>()
        var currentPos = 0
        var cardCount = 0
        
        // 🚀 用於追蹤已發送過 HTTP 請求的 PID，避免重複請求
        val fetchedPids = mutableSetOf<String>()

        while (currentPos < assistantBuffer.length) {
            val startTag = "[[START]]"
            val endTag = "[[END]]"
            
            val startIndex = assistantBuffer.indexOf(startTag, currentPos)
            
            if (startIndex == -1) {
                val remaining = assistantBuffer.substring(currentPos)
                val possibleTagIndex = remaining.lastIndexOf('[')
                if (possibleTagIndex != -1 && possibleTagIndex > remaining.length - startTag.length) {
                    val textToDisplay = remaining.substring(0, possibleTagIndex)
                    if (textToDisplay.isNotEmpty()) segments.add(text(textToDisplay))
                } else {
                    segments.add(text(remaining))
                }
                break
            } else {
                if (startIndex > currentPos) {
                    segments.add(text(assistantBuffer.substring(currentPos, startIndex)))
                }
                
                val contentStart = startIndex + startTag.length
                val endIndex = assistantBuffer.indexOf(endTag, contentStart)
                
                if (endIndex == -1) {
                    // 🚀 找到了 START 但沒找到 END，表示卡片內容還在傳輸中
                    val rawCardContent = assistantBuffer.substring(contentStart)
                    
                    // 嘗試在未完成的卡片中尋找 [[PID]]
                    val pidStart = rawCardContent.indexOf("[[")
                    val pidEnd = if (pidStart != -1) rawCardContent.indexOf("]]", pidStart + 2) else -1
                    
                    val cleanContent = if (pidStart != -1 && pidEnd != -1) {
                        rawCardContent.substring(pidEnd + 2)
                    } else {
                        rawCardContent
                    }
                    
                    val extractedPid = if (pidStart != -1 && pidEnd != -1) rawCardContent.substring(pidStart + 2, pidEnd) else ""
                    val parsedCardData = parseStoreCardData(extractedPid, rawCardContent)
                    segments.add(storeCard(cleanContent, cardCount++, parsedCardData, isCompleted = false))
                    break
                } else {
                    // 找到了完整的卡片 [[START]][[180]]內容[[END]]
                    val fullCardContent = assistantBuffer.substring(contentStart, endIndex)
                    
                    // 🚀 固定格式解析：[[START]] 後面緊接 [[180]]
                    var pid: String? = null
                    var displayContent = fullCardContent
                    
                    if (fullCardContent.startsWith("[[")) {
                        val pidClosingIndex = fullCardContent.indexOf("]]")
                        if (pidClosingIndex != -1) {
                            pid = fullCardContent.substring(2, pidClosingIndex) // 取得 180
                            displayContent = fullCardContent.substring(pidClosingIndex + 2) // 取得後面的文字內容
                            
                            // 將解析出的 PID 存入當前 Message 的 pids 清單中
                            val currentPids = messages[index].pids.toMutableList()
                            val currentCardIndex = cardCount 
                            
                            while (currentPids.size <= currentCardIndex) currentPids.add("")
                            if (currentPids[currentCardIndex] != pid) {
                                currentPids[currentCardIndex] = pid
                                messages[index] = messages[index].copy(pids = currentPids)
                                
                                // 立即觸發詳細資料請求
                                if (!fetchedPids.contains(pid)) {
                                    buildHttpRequestUrls(LocationHelper.currentLat, LocationHelper.currentLng, listOf(pid))
                                        .forEach { HttpClient.send(it) }
                                    fetchedPids.add(pid)
                                    AppLog.i("偵測到 PID: $pid，發動 HTTP 請求", MODULE)
                                }
                            }
                        }
                    }
                    
                    val parsedCardData = parseStoreCardData(pid ?: "", displayContent)
                    segments.add(storeCard(displayContent, cardCount++, parsedCardData))
                    currentPos = endIndex + endTag.length
                }
            }
        }
        
        // 🚀 淨化段落之間的過度換行 (壓縮連續換行，並消除卡片上下多餘的空行)
        val cleanedSegments = mutableListOf<MessageSegment>()
        for (i in segments.indices) {
            val seg = segments[i]
            if (seg is text) {
                var cleanStr = seg.content.replace(Regex("\n{3,}"), "\n\n")
                val prevIsCard = i > 0 && segments[i - 1] is storeCard
                val nextIsCard = i < segments.size - 1 && segments[i + 1] is storeCard
                
                if (prevIsCard) cleanStr = cleanStr.trimStart('\n', '\r')
                if (nextIsCard) cleanStr = cleanStr.trimEnd('\n', '\r')
                
                if (cleanStr.isNotEmpty()) {
                    cleanedSegments.add(text(cleanStr))
                }
            } else {
                cleanedSegments.add(seg)
            }
        }

        messages[index] = messages[index].copy(message = cleanedSegments)
        StoreDataManager.onSummaryTextReceived(newText)
    }

    @SuppressLint("MissingPermission")
    fun sendMessage(context: Context) {
        val t = inputText.trim()
        if (t.isEmpty()) return
        
        // 一旦開始發送訊息，推薦標籤就永久隱藏
        isRecommendationDismissed = true

        inputText = ""
        httpSent = false
        assistantBuffer = "" // 重置緩衝區
        StoreDataManager.resetSummary()

        messages.add(ChatMessage(role = "user", message = listOf(text(t))))
        isChatDone = false
        messages.add(ChatMessage(role = "assistant", message = emptyList()))

        sendToSocket(t)
    }

    private fun sendToSocket(query: String) {
        val requestJson = buildSocketRequest(query, LocationHelper.currentLat, LocationHelper.currentLng)
        AppLog.i("資料內容：$requestJson | 傳送到 WebSocket", MODULE)
        
        if (SocketClient.isConnected) {
            SocketClient.send(requestJson)
        }
    }


    fun stopStreaming() {
        isChatDone = true
        SocketClient.stopStreaming()
        if (messages.lastOrNull()?.role == "assistant") {
            val lastMsg = messages.last()
            // 🚀 規則 3：按下 Stop 時，將尚未完成 (!isCompleted) 的 Loading 霓光卡片移除
            val cleanedSegments = lastMsg.message.filter { segment ->
                if (segment is storeCard) {
                    segment.isCompleted
                } else {
                    true
                }
            }
            if (cleanedSegments.isEmpty()) {
                messages.removeAt(messages.lastIndex)
            } else {
                messages[messages.lastIndex] = lastMsg.copy(message = cleanedSegments)
            }
        }
    }

    fun resetChat() {
        messages.clear()
        SocketClient.CommandClear()
        assistantBuffer = "" // 重置緩衝區
        StoreDataManager.clearDetails()
        StoreDataManager.resetSummary()
        httpSent = false
        isChatDone = true
    }
}
