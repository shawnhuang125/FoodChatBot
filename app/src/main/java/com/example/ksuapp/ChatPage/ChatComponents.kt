package com.example.ksuapp.ChatPage

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ksuapp.R
import com.example.ksuapp.ui.theme.*

@Composable
fun TitleBar(status: String, onMenuClick: () -> Unit, onNewClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .background(GastroSurface) // 🚀 改用 Surface 色，拉開與內容的層次
            .drawBehind {
                // 🚀 加上一條極淡的品牌色底線，建立物理邊界感
                val strokeWidth = 0.5.dp.toPx()
                drawLine(
                    color = Color.White.copy(alpha = 0.08f),
                    start = androidx.compose.ui.geometry.Offset(0f, size.height),
                    end = androidx.compose.ui.geometry.Offset(size.width, size.height),
                    strokeWidth = strokeWidth
                )
            }
            .padding(horizontal = 16.dp)
    ) {
        // 🚀 左側選單按鈕 - 改用品牌色
        IconButton(
            onClick = onMenuClick,
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            Icon(
                imageVector = Icons.Filled.Menu,
                contentDescription = stringResource(R.string.menu_title),
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }

        // 🚀 中央標題與狀態
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "GastroBot",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            if (status.isNotEmpty()) {
                Text(
                    text = status,
                    color = if (status == "連線成功") GastroSecondary else GastroPrimary.copy(alpha = 0.8f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 🚀 右側重置按鈕 - 更加精緻
        IconButton(
            onClick = onNewClick,
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(Color.White.copy(alpha = 0.1f), CircleShape)
                    .border(0.5.dp, Color.White.copy(alpha = 0.2f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.refresh_chat),
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BottomInputBar(
    inputBg: Color, sendBg: Color, sendFg: Color, text: String, isChatDone: Boolean,
    onTextChange: (String) -> Unit, onStop: () -> Unit, onSend: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val isImeVisible = WindowInsets.isImeVisible

    // 🚀 當鍵盤收下 OR AI 回應完畢時，自動清除焦點與復原顏色
    LaunchedEffect(isImeVisible, isChatDone) {
        if (!isImeVisible && isChatDone) {
            focusManager.clearFocus()
            isFocused = false
        }
    }

    val isActive = (isFocused && isImeVisible) || !isChatDone

    // 🚀 雙向對稱絲滑的邊框透明度與厚度漸變動畫 (與點擊亮起完全相同的 350ms 曲線)
    val borderAlpha by animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "borderAlpha"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isActive) 3.5.dp else 1.dp,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "borderWidth"
    )

    // 🚀 指定輸入框邊框顏色 R: 0.220, G: 0.443, B: 0.882
    val inputBorderColor = Color(red = 0.220f, green = 0.443f, blue = 0.882f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.CenterEnd
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(GastroSurface)
                    .border(
                        width = borderWidth,
                        color = if (isActive) inputBorderColor.copy(alpha = borderAlpha) else Color.White.copy(alpha = 0.05f),
                        shape = RoundedCornerShape(28.dp)
                    )
                    .padding(start = 20.dp, end = 64.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                // 🚀 關鍵修復：提示文字先繪製，輸入游標後繪製，確保游標光標永遠浮在提示文字上方最上層！
                if (text.isEmpty()) {
                    Text(
                        text = stringResource(R.string.chat_input_placeholder),
                        color = GastroTextSecondary,
                        fontSize = 16.sp
                    )
                }
                BasicTextField(
                    value = text,
                    onValueChange = onTextChange,
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                    cursorBrush = SolidColor(Color.Black),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState -> isFocused = focusState.isFocused }
                )
            }
            
            // 🚀 傳送/停止按鈕 (3種動態狀態)
            val stopRedSoftBg = Color(0xFFEF4444).copy(alpha = 0.22f)
            val stopRedBorder = Color(0xFFF87171).copy(alpha = 0.65f)

            val buttonBgColor = when {
                !isChatDone -> stopRedSoftBg // 狀態 3：Stop 淡暗紅色底
                text.isNotEmpty() -> inputBorderColor // 狀態 2：有文字時變輸入框邊框藍色
                else -> Color.White.copy(alpha = 0.08f) // 狀態 1：無文字時淡灰色
            }

            val buttonBorderColor = when {
                !isChatDone -> stopRedBorder // 狀態 3：稍微亮一點的紅邊框
                text.isNotEmpty() -> inputBorderColor
                else -> Color.White.copy(alpha = 0.15f)
            }

            val iconTint = when {
                text.isNotEmpty() -> Color.White // 狀態 2：純白箭頭
                else -> GastroTextSecondary.copy(alpha = 0.4f) // 狀態 1：淡灰色
            }

            Box(
                modifier = Modifier
                    .padding(end = 6.dp)
                    .size(44.dp)
                    .bouncyClick { 
                        if (isChatDone) { if (text.isNotEmpty()) onSend() } else onStop() 
                    }
                    .clip(CircleShape)
                    .background(buttonBgColor)
                    .border(1.dp, buttonBorderColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (isChatDone) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Send",
                        tint = iconTint
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .background(Color(0xFFF87171), shape = RoundedCornerShape(3.dp))
                    )
                }
            }
        }
    }
}

@Composable
fun RecommendationChip(tag: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = GastroPrimary.copy(alpha = 0.15f),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, GastroPrimary.copy(alpha = 0.3f)),
        modifier = Modifier.height(38.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = tag,
                color = GastroPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun LoadingIndicator() {
    val infiniteTransition = rememberInfiniteTransition(label = "orbitArc")
    
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotationAngle"
    )

    // 🚀 忽長忽短的弧線長度動畫 (25度 ~ 120度 呼吸伸縮)
    val currentSweepAngle by infiniteTransition.animateFloat(
        initialValue = 25f,
        targetValue = 120f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sweepAngle"
    )

    // 🚀 訊息 Loading 專屬配色：藍色為主 (#2563EB, #3B82F6)，紫色為輔 (#8B5CF6)
    val primaryBlue = Color(0xFF2563EB)
    val electricBlue = Color(0xFF3B82F6)
    val accentPurple = Color(0xFF8B5CF6)
    val neonArcBrush = remember {
        Brush.sweepGradient(listOf(primaryBlue, electricBlue, accentPurple, primaryBlue))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(GastroBackground)
                .drawBehind {
                    val strokeWidth = 3.dp.toPx()
                    val diameter = size.minDimension - strokeWidth
                    val topLeftOffset = strokeWidth / 2f

                    // 🚀 繪製側邊旋轉環繞且忽長忽短的藍紫漸層弧線
                    drawArc(
                        brush = neonArcBrush,
                        startAngle = rotationAngle,
                        sweepAngle = currentSweepAngle,
                        useCenter = false,
                        topLeft = Offset(topLeftOffset, topLeftOffset),
                        size = Size(diameter, diameter),
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Restaurant,
                contentDescription = "Loading",
                tint = electricBlue,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
