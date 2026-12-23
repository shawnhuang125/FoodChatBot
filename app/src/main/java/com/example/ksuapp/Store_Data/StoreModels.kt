package com.example.ksuapp.Store_Data

data class StorePidData(
    val pids: List<String>
)

data class StoreSummaryCardModel(
    val pid: String,
    val name: String,
    val summary: String? = null
)

data class StoreCardData(
    val pid: String = "",
    val name: String = "",
    val rating: String = "",
    val price: String = "",
    val type: String = "",
    val imageUrl: String? = null
)

fun parseStoreCardData(pid: String, rawContent: String): StoreCardData {
    var name = ""
    var rating = ""
    var price = ""
    var type = ""
    var imageUrl: String? = null

    val nameMatch = Regex("\\[\\[NAME\\]\\](.*?)\\[\\[NAME\\]\\]", RegexOption.DOT_MATCHES_ALL).find(rawContent)
    if (nameMatch != null) {
        name = nameMatch.groupValues[1]
            .replace("- 店名：", "")
            .replace("店名：", "")
            .replace("[", "").replace("]", "")
            .trim()
    }

    val typeMatch = Regex("\\[\\[TYPE\\]\\](.*?)\\[\\[TYPE\\]\\]", RegexOption.DOT_MATCHES_ALL).find(rawContent)
    if (typeMatch != null) {
        val rawType = typeMatch.groupValues[1]
            .replace("- 店家種類：", "")
            .replace("店家種類：", "")
            .replace("[", "").replace("]", "")
            .trim()
        type = if (rawType == "無" || rawType.isBlank()) "美食店家" else rawType
    }

    val ratingMatch = Regex("\\[\\[RATING\\]\\](.*?)\\[\\[RATING\\]\\]", RegexOption.DOT_MATCHES_ALL).find(rawContent)
    if (ratingMatch != null) {
        rating = ratingMatch.groupValues[1]
            .replace("- 評分：", "")
            .replace("評分：", "")
            .replace("[", "").replace("]", "")
            .trim()
    }

    val priceMatch = Regex("\\[\\[PRICE\\]\\](.*?)\\[\\[PRICE\\]\\]", RegexOption.DOT_MATCHES_ALL).find(rawContent)
    if (priceMatch != null) {
        price = priceMatch.groupValues[1]
            .replace("[", "").replace("]", "")
            .trim()
    }

    val imageMatch = Regex("\\[\\[IMAGE\\]\\](.*?)\\[\\[IMAGE\\]\\]", RegexOption.DOT_MATCHES_ALL).find(rawContent)
    if (imageMatch != null) {
        val rawImg = imageMatch.groupValues[1].replace("[", "").replace("]", "").trim()
        if (rawImg.startsWith("http")) {
            imageUrl = rawImg
        }
    }

    if (name.isBlank()) {
        val lines = rawContent.lines().map { it.trim() }.filter { it.isNotBlank() }
        for (line in lines) {
            if (line.startsWith("店名：") || line.startsWith("- 店名：")) {
                name = line.replace("- 店名：", "").replace("店名：", "").trim()
            } else if (line.startsWith("評分：") || line.startsWith("- 評分：")) {
                rating = line.replace("- 評分：", "").replace("評分：", "").trim()
            } else if (line.contains("NT$")) {
                price = line.replace("[[PRICE]]", "").replace("[", "").replace("]", "").trim()
            } else if (name.isBlank() && !line.startsWith("[[")) {
                name = line.substringBefore("：").trim()
            }
        }
    }

    // 🚀 清理所有欄位中殘留的特殊標籤 (例如 [[PRICE]])
    fun cleanTags(str: String): String {
        return str
            .replace(Regex("\\[\\[.*?\\]\\]"), "")
            .replace("- 店名：", "")
            .replace("店名：", "")
            .replace("- 評分：", "")
            .replace("評分：", "")
            .replace("- 店家種類：", "")
            .replace("店家種類：", "")
            .replace("[", "")
            .replace("]", "")
            .trim()
    }

    name = cleanTags(name)
    rating = cleanTags(rating)
    price = cleanTags(price)
    type = cleanTags(type)

    return StoreCardData(
        pid = pid,
        name = if (name.isBlank()) "精選店家" else name,
        rating = if (rating.isBlank()) "5.0" else rating,
        price = price,
        type = if (type.isBlank()) "美食店家" else type,
        imageUrl = imageUrl
    )
}

data class StoreDetailData(
    val id: Int,
    val name: String,
    val address: String,
    val phone: String,
    val website: String,
    val opening_hours: Map<String, String>,
    val rating: Double,
    val distance: String,
    val facility_tags: List<String>,
    val attributes_tags: List<String>,
    val merchant_categories: String,
    val map_url: String,
    val photos: List<String>,
    val price_level: String = ""
)

data class StoreDetail(
    val pid: String,
    val name: String,
    val rating: Double,
    val photos: List<String>,
    val summary: String?,
    val description: String,
    val address: String,
    val phone: String,
    val openingHours: Map<String, String>,
    val facilityTags: List<String>,
    val distance: String,
    val website: String,
    val map_url: String,
    val attributesTags: List<String>,
    val priceLevel: String = ""
)

fun StoreDetailData.toStoreDetail(summary: String = ""): StoreDetail = StoreDetail(
    pid = id.toString(),
    name = name,
    rating = rating,
    photos = photos,
    summary = summary,
    description = merchant_categories,
    address = address,
    phone = phone,
    openingHours = opening_hours,
    facilityTags = facility_tags,
    distance = distance,
    website = website,
    map_url = map_url,
    attributesTags = attributes_tags,
    priceLevel = price_level
)
