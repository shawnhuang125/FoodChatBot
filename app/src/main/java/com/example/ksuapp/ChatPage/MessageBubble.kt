package com.example.ksuapp.ChatPage

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ksuapp.Store_Data.StoreSummaryCard
import com.example.ksuapp.Store_Data.parseStoreCardData
import com.example.ksuapp.ui.theme.*

@Composable
fun MessageBubble(
    message: List<MessageSegment>,
    isUser: Boolean,
    onStoreClick: (MessageSegment) -> Unit
) {
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val maxBubbleWidth = if (isUser) screenWidth * 0.80f else screenWidth * 0.96f

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        // 🚀 氣泡出現動畫
        var visible by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { visible = true }

        AnimatedVisibility(
            visible = visible,
            // 🚀 將氣泡的淡入與向上滑動動畫拉長至 800ms，讓呈現更柔和、不突兀
            enter = slideInVertically(
                initialOffsetY = { 30 },
                animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(durationMillis = 800, easing = LinearOutSlowInEasing)),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .padding(vertical = 4.dp, horizontal = 4.dp)
                    .widthIn(max = maxBubbleWidth)
                    .background(
                        color = if (isUser) GastroBubbleUser else GastroBubbleAI,
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isUser) 18.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 18.dp
                        )
                    )
                    .border(
                        width = 0.5.dp,
                        color = if (isUser) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isUser) 18.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 18.dp
                        )
                    )
                    .padding(vertical = 10.dp, horizontal = 14.dp)
            ) {
                SelectionContainer {
                    Column(
                        modifier = Modifier.animateContentSize(
                            animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)
                        )
                    ) {
                        message.forEach { segment ->
                            when (segment) {
                                is text -> {
                                    Text(
                                        text = segment.content,
                                        color = Color.White,
                                        fontSize = 15.sp,
                                        lineHeight = 22.sp
                                    )
                                }
                                is storeCard -> {
                                    Spacer(modifier = Modifier.height(22.dp))
                                    val cardData = segment.cardData ?: parseStoreCardData("", segment.content)
                                    StoreSummaryCard(
                                        cardData = cardData,
                                        isCompleted = segment.isCompleted,
                                        onClick = { onStoreClick(segment) }
                                    )
                                    Spacer(modifier = Modifier.height(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
