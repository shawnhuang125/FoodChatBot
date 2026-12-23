package com.example.ksuapp.Store_Data

import androidx.compose.runtime.mutableStateListOf

object StoreDataManager {
    private val storeDetailList = mutableStateListOf<StoreDetailData>()

    private val listeners = mutableListOf<(StoreDetailData) -> Unit>()

    @Volatile
    private var isSummaryCollecting = false

    var onDetailUpdated: ((StoreDetailData) -> Unit)?
        get() = null
        set(value) {
            value?.let { listeners.add(it) }
        }

    fun addOnDetailUpdatedListener(listener: (StoreDetailData) -> Unit) {
        listeners.add(listener)
    }

    fun upsertDetail(store: StoreDetailData) {
        val index = storeDetailList.indexOfFirst { it.id == store.id }
        if (index >= 0) {
            storeDetailList[index] = store
        } else {
            storeDetailList.add(store)
        }
        listeners.forEach { it.invoke(store) }
    }

    fun findDetailById(pid: String): StoreDetailData? {
        return storeDetailList.find { it.id.toString() == pid }
    }

    fun findDetailBySummary(summaryText: String): StoreDetailData? {
        val normalizedSummary = normalize(summaryText)
        return storeDetailList.firstOrNull { store ->
            val normalizedName = normalize(store.name)
            normalizedSummary.startsWith(normalizedName)
        }
    }

    fun onSummaryTextReceived(text: String) {
        when {
            text.contains("[[START]]") -> isSummaryCollecting = true
            text.contains("[[END]]") -> isSummaryCollecting = false
        }
    }

    fun isSummaryCollecting(): Boolean = isSummaryCollecting

    fun resetSummary() {
        isSummaryCollecting = false
    }

    fun clearDetails() {
        storeDetailList.clear()
    }

    private fun normalize(text: String): String {
        return text.replace(" ", "").replace("　", "").replace("\n", "").trim()
    }
}
