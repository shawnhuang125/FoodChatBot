package com.example.ksuapp.Store_Data

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.example.ksuapp.ChatPage.bouncyClick
import com.example.ksuapp.ui.theme.GastroSurface
import com.example.ksuapp.ui.theme.GastroTextSecondary

@Composable
fun GeneratingStoreCard() {
    val infiniteTransition = rememberInfiniteTransition(label = "generatingBorder")
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotationAngle"
    )

    // 🚀 卡片 Loading 專屬配色：寶藍/電光藍為主 (#2563EB, #3B82F6)，紫色為輔 (#8B5CF6)
    val neonBlueBrush = remember(rotationAngle) {
        val colors = listOf(
            Color(0xFF2563EB), // 寶藍
            Color(0xFF3B82F6), // 電光藍
            Color(0xFF8B5CF6), // 魅惑紫 (輔色)
            Color(0xFF1D4ED8), // 深藍
            Color(0xFF2563EB)  // 寶藍
        )
        val angleRad = Math.toRadians(rotationAngle.toDouble())
        val startX = (500f * Math.cos(angleRad)).toFloat() + 250f
        val startY = (500f * Math.sin(angleRad)).toFloat() + 250f
        val endX = (500f * Math.cos(angleRad + Math.PI)).toFloat() + 250f
        val endY = (500f * Math.sin(angleRad + Math.PI)).toFloat() + 250f

        Brush.linearGradient(
            colors = colors,
            start = Offset(startX, startY),
            end = Offset(endX, endY)
        )
    }

    Surface(
        color = GastroSurface,
        shape = RoundedCornerShape(22.dp),
        border = androidx.compose.foundation.BorderStroke(2.5.dp, neonBlueBrush),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2563EB).copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Restaurant,
                    contentDescription = null,
                    tint = Color(0xFF3B82F6),
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "正在生成店家卡片",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "載入中...",
                    color = Color(0xFF60A5FA).copy(alpha = 0.9f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun StoreSummaryCard(
    cardData: StoreCardData,
    isCompleted: Boolean = true,
    onClick: () -> Unit
) {
    if (!isCompleted) {
        GeneratingStoreCard()
    } else {
        Surface(
            onClick = onClick,
            color = GastroSurface,
            shape = RoundedCornerShape(22.dp),
            border = androidx.compose.foundation.BorderStroke(0.5.dp, Color.White.copy(alpha = 0.12f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .bouncyClick { onClick() }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
                    .height(IntrinsicSize.Min), // 🚀 讓 Row 的高度由內部元素決定
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 🚀 左側 110x110 圓角照片 (放大圖片)
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.05f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!cardData.imageUrl.isNullOrBlank() && cardData.imageUrl.startsWith("http")) {
                        Image(
                            painter = rememberAsyncImagePainter(cardData.imageUrl),
                            contentDescription = cardData.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                // 🚀 右側店家資訊欄 (高度綁定圖片，兩端對齊)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(), // 🚀 填滿與圖片一樣的高度
                    verticalArrangement = Arrangement.SpaceBetween // 🚀 上下切齊
                ) {
                    // 1. 店名 (置頂)
                    Text(
                        text = cardData.name.ifBlank { "精選店家" },
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 22.sp
                    )

                    // 2. 中間群組：評分與價格 (綁在一起，距離適中)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val ratingText = if (cardData.rating.isNotBlank()) "${cardData.rating} ⭐️" else "5.0 ⭐️"
                        Text(
                            text = ratingText,
                            color = GastroTextSecondary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )

                        if (cardData.price.isNotBlank()) {
                            Text(
                                text = cardData.price,
                                color = GastroTextSecondary.copy(alpha = 0.8f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }

                    // 3. 店家種類 (置底切齊)
                    val displayType = if (cardData.type.isBlank() || cardData.type == "無") "美食店家" else cardData.type
                    Text(
                        text = "🍜 $displayType",
                        color = GastroTextSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
