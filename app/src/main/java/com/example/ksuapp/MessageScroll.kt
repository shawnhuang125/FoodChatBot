package com.example.ksuapp

import androidx.compose.foundation.lazy.LazyListState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

fun LazyListState.scrollToBottom(
    messagesCount: Int,
    scope: CoroutineScope,
    shouldAutoScroll: Boolean
) {
    // 🚀 如果不應自動捲動，或正在手動操作中，則不執行
    if (!shouldAutoScroll || messagesCount <= 0 || isScrollInProgress) return

    scope.launch {
        // 使用大型 offset (10000) 確保對齊項目的最底部，解決長訊息或卡片無法看清底部文字的問題
        this@scrollToBottom.scrollToItem(messagesCount - 1, 10000)
    }
}
