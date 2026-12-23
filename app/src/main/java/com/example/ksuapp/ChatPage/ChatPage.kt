package com.example.ksuapp.ChatPage

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ksuapp.FavoritePage.FavoriteStorePage
import com.example.ksuapp.R
import com.example.ksuapp.Store_Data.StoreDataManager
import com.example.ksuapp.Store_Data.StoreDetailed
import com.example.ksuapp.Store_Data.StoreDetail
import com.example.ksuapp.Store_Data.toStoreDetail
import com.example.ksuapp.scrollToBottom
import com.example.ksuapp.ui.theme.*
import kotlinx.coroutines.launch

// 🚀 萬用 Q 彈按壓動畫 Modifier (採用 Google Compose 官方 interactionSource 抗中斷監聽)
fun Modifier.bouncyClick(onClick: () -> Unit) = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "scale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatPage(viewModel: ChatViewModel = viewModel()) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var userHasScrolledUp by remember { mutableStateOf(false) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current

    // 🚀 背景卡片縮放與連線狀態卡片浮起動畫
    val isStatusActive = viewModel.connectionStatus.isNotEmpty()
    val targetScale = if (viewModel.showMenu) 0.95f else if (isStatusActive) 0.96f else 1f
    val targetCorner = if (viewModel.showMenu || isStatusActive) 24.dp else 0.dp

    val mainScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "mainScale"
    )
    val mainCorner by animateDpAsState(
        targetValue = targetCorner,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "mainCorner"
    )

    // 🚀 旋轉流動霓光漸層邊框動畫
    val infiniteTransition = rememberInfiniteTransition(label = "flowBorder")
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotationAngle"
    )

    val borderAlpha by animateFloatAsState(
        targetValue = if (viewModel.connectionStatus.isNotEmpty()) 1f else 0f,
        animationSpec = tween(durationMillis = 600),
        label = "borderAlpha"
    )

    val flowingBrush = remember(viewModel.connectionStatus, rotationAngle, borderAlpha) {
        if (borderAlpha <= 0.01f) {
            Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
        } else {
            val isSuccess = viewModel.connectionStatus == "連線成功"
            val baseColor = if (isSuccess) GastroSecondary else GastroPrimary
            val glowColor = if (isSuccess) Color(0xFF90FFBF) else Color(0xFFFFB380)
            val dimColor = baseColor.copy(alpha = 0.25f)

            val colors = listOf(
                baseColor.copy(alpha = 0.85f * borderAlpha),
                glowColor.copy(alpha = 1.0f * borderAlpha),
                dimColor.copy(alpha = 0.3f * borderAlpha),
                glowColor.copy(alpha = 0.9f * borderAlpha),
                baseColor.copy(alpha = 0.85f * borderAlpha)
            )

            val angleRad = Math.toRadians(rotationAngle.toDouble())
            val startX = (800f * Math.cos(angleRad)).toFloat() + 400f
            val startY = (800f * Math.sin(angleRad)).toFloat() + 800f
            val endX = (800f * Math.cos(angleRad + Math.PI)).toFloat() + 400f
            val endY = (800f * Math.sin(angleRad + Math.PI)).toFloat() + 800f

            Brush.linearGradient(
                colors = colors,
                start = Offset(startX, startY),
                end = Offset(endX, endY)
            )
        }
    }

    val lastMessageContent = remember {
        derivedStateOf { viewModel.messages.lastOrNull()?.message?.lastOrNull()?.let { 
            if (it is text) it.content else if (it is storeCard) it.content else ""
        } ?: "" }
    }

    // 當發送新訊息或重置時，重置手動捲動狀態
    LaunchedEffect(viewModel.messages.size) {
        userHasScrolledUp = false
    }

    // 監聽使用者是否有手動向上滑動（若有，不強行搶走控制權）
    LaunchedEffect(listState) {
        snapshotFlow {
            listState.isScrollInProgress to listState.canScrollForward
        }.collect { (isScrolling, canScrollForward) ->
            if (isScrolling && canScrollForward) {
                userHasScrolledUp = true
            } else if (!canScrollForward) {
                userHasScrolledUp = false
            }
        }
    }

    LaunchedEffect(viewModel.messages.size, lastMessageContent.value) {
        listState.scrollToBottom(viewModel.messages.size, scope, !userHasScrolledUp)
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AnimatedContent(
            targetState = viewModel.currentScreen,
            transitionSpec = {
                if (targetState > initialState) {
                    slideInHorizontally { it } + fadeIn() togetherWith slideOutHorizontally { -it } + fadeOut()
                } else {
                    slideInHorizontally { -it } + fadeIn() togetherWith slideOutHorizontally { it } + fadeOut()
                }.using(SizeTransform(clip = false))
            },
            label = "screen"
        ) { screen ->
            when (screen) {
                0 -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(mainScale)
                            .clip(RoundedCornerShape(mainCorner))
                            .background(GastroBackground)
                            .border(if (isStatusActive) 4.5.dp else 0.dp, flowingBrush, RoundedCornerShape(mainCorner))
                            .imePadding()
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Spacer(modifier = Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(GastroSurface))
                            TitleBar(status = viewModel.connectionStatus, onMenuClick = { viewModel.showMenu = true }, onNewClick = { viewModel.resetChat(); scope.launch { listState.scrollToItem(0) } })
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 20.dp, start = 12.dp, end = 12.dp, top = 8.dp)) {
                                    items(viewModel.messages) { msg ->
                                        if (msg.role == "user") MessageBubble(message = msg.message, isUser = true, onStoreClick = {})
                                        else if (msg.role == "assistant" && msg.message.isEmpty()) LoadingIndicator()
                                        else MessageBubble(message = msg.message, isUser = false, onStoreClick = { segment ->
                                            if (segment is storeCard) {
                                                val pid = msg.pids.getOrNull(segment.index)
                                                StoreDataManager.findDetailById(pid ?: "")?.let { detail ->
                                                    viewModel.recordInterests(detail.attributes_tags)
                                                    viewModel.selectedStore = detail.toStoreDetail(summary = segment.content)
                                                    viewModel.showDetail = true
                                                }
                                            }
                                        })
                                    }
                                }
                                if (viewModel.messages.isEmpty() && !viewModel.isRecommendationDismissed && viewModel.recommendedTags.isNotEmpty()) {
                                    Column(modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(text = "💡 不知道想吃什麼？試試看：", color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(horizontal = 16.dp)) {
                                            viewModel.recommendedTags.forEach { tag -> RecommendationChip(tag = tag) { viewModel.sendRecommendedQuery(tag) } }
                                        }
                                    }
                                }
                            }
                            Box(modifier = Modifier.background(GastroBackground).navigationBarsPadding()) {
                                BottomInputBar(inputBg = GastroSurface, sendBg = GastroPrimary, sendFg = Color.Black, text = viewModel.inputText, isChatDone = viewModel.isChatDone, onTextChange = { viewModel.inputText = it }, onStop = { viewModel.stopStreaming() }, onSend = { keyboardController?.hide(); viewModel.sendMessage(context); scope.launch { listState.animateScrollToItem(viewModel.messages.size - 1); userHasScrolledUp = false } })
                            }
                        }
                    }
                }
                1 -> FavoriteStorePage(onBack = { viewModel.currentScreen = 0 })
            }
        }

        AnimatedVisibility(visible = viewModel.showMenu, enter = slideInHorizontally(animationSpec = spring(stiffness = Spring.StiffnessLow)) + fadeIn(), exit = slideOutHorizontally() + fadeOut()) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures(onTap = { viewModel.showMenu = false }) })
                Column(modifier = Modifier.fillMaxHeight().fillMaxWidth(0.45f).background(GastroSurface).border(0.5.dp, Color.White.copy(0.05f)).pointerInput(Unit) { detectTapGestures {} }) {
                    Spacer(modifier = Modifier.height(80.dp))
                    MenuItem(text = stringResource(R.string.my_favorites)) { viewModel.showMenu = false; viewModel.currentScreen = 1 }
                    Spacer(modifier = Modifier.weight(1f))
                    Text(text = "v ${com.example.ksuapp.BuildConfig.VERSION_NAME}", color = GastroPrimary.copy(0.6f), fontSize = 10.sp, modifier = Modifier.padding(20.dp).navigationBarsPadding())
                }
            }
        }

        if (viewModel.showDetail && viewModel.selectedStore != null) {
            ModalBottomSheet(onDismissRequest = { viewModel.showDetail = false }, sheetState = sheetState, containerColor = GastroSurface, dragHandle = null) {
                StoreDetailed(store = viewModel.selectedStore!!, onClose = { viewModel.showDetail = false })
            }
        }
    }
}

@Composable
private fun MenuItem(text: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = Color.White.copy(alpha = 0.05f),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(0.5.dp, Color.White.copy(alpha = 0.1f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .bouncyClick { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Bookmark,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = text,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
