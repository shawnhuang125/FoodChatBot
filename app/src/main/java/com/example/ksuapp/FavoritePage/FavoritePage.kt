package com.example.ksuapp.FavoritePage

import com.example.ksuapp.Database.*

import android.content.ClipData
import android.content.ClipDescription
import androidx.compose.animation.*
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.draganddrop.dragAndDropSource
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.DragAndDropTransferData
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ksuapp.R
import com.example.ksuapp.Store_Data.StoreDetailed
import com.example.ksuapp.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun getIconByName(name: String): ImageVector {
    return when (name) {
        "Favorite" -> Icons.Default.Favorite
        "Star" -> Icons.Default.Star
        "Home" -> Icons.Default.Home
        "Restaurant" -> Icons.Default.Restaurant
        "LocalDrink" -> Icons.Default.LocalDrink
        "ShoppingCart" -> Icons.Default.ShoppingCart
        "Store" -> Icons.Default.Store
        else -> Icons.Default.Folder
    }
}

val availableIcons = listOf("Folder", "Favorite", "Star", "Home", "Restaurant", "LocalDrink", "ShoppingCart", "Store")
val availableColors = listOf("#66BB6A", "#FF5252", "#64B5F6", "#FFD740", "#BA68C8", "#FF9800", "#90A4AE")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun FavoriteStorePage(
    onBack: () -> Unit,
    viewModel: FavoriteViewModel = viewModel()
) {
    val foldersWithStores by viewModel.folders.collectAsState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    Box(modifier = Modifier.fillMaxSize().background(GastroBackground).navigationBarsPadding()) {
        AnimatedContent(
            targetState = viewModel.isSearchMode,
            transitionSpec = {
                if (targetState) {
                    slideInVertically { -it } + fadeIn() togetherWith fadeOut()
                } else {
                    fadeIn() togetherWith slideOutVertically { -it } + fadeOut()
                }
            },
            label = "search"
        ) { isSearch ->
            if (!isSearch) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.fillMaxWidth().padding(top = 48.dp, bottom = 8.dp).height(56.dp)) {
                        IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp)) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Text(text = stringResource(R.string.my_favorites), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Center))
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 100.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        foldersWithStores.forEach { item ->
                            val folder = item.folder
                            val stores = item.stores
                            val isExpanded = viewModel.expandedStates[folder.name] ?: true
                            val isFolderHovering = viewModel.hoveringFolders[folder.id] ?: false

                            item(key = "header_${folder.id}") {
                                val dndTarget = remember(folder) {
                                    object : DragAndDropTarget {
                                        override fun onDrop(event: DragAndDropEvent): Boolean {
                                            viewModel.isDraggingStore = false
                                            viewModel.setFolderHovering(folder.id, false)
                                            val text = event.toAndroidDragEvent().clipData?.getItemAt(0)?.text?.toString() ?: return false
                                            viewModel.moveStore(pid = text, toFolderId = folder.id)
                                            return true
                                        }
                                        override fun onEntered(event: DragAndDropEvent) { viewModel.setFolderHovering(folder.id, true) }
                                        override fun onExited(event: DragAndDropEvent) { viewModel.setFolderHovering(folder.id, false) }
                                        override fun onEnded(event: DragAndDropEvent) {
                                            viewModel.isDraggingStore = false
                                            viewModel.setFolderHovering(folder.id, false)
                                        }
                                    }
                                }

                                FolderHeaderItem(
                                    folder = folder,
                                    storeCount = stores.size,
                                    isExpanded = isExpanded,
                                    isHovering = isFolderHovering,
                                    isDraggingStore = viewModel.isDraggingStore,
                                    dndTarget = dndTarget,
                                    onToggle = { viewModel.toggleFolder(folder.name) },
                                    onDelete = { viewModel.removeFolder(folder) }
                                )
                            }

                            if (isExpanded) {
                                items(stores, key = { "store_${it.pid}_${folder.id}" }) { store ->
                                    FavoriteStoreItem(
                                        storeName = store.name,
                                        pid = store.pid,
                                        isHovering = isFolderHovering,
                                        isDraggingStore = viewModel.isDraggingStore, // 🚀 傳入全域拖曳狀態
                                        dndTarget = null,
                                        onClick = { viewModel.loadStoreDetail(store.pid, store.name) },
                                        onDragStart = { viewModel.isDraggingStore = true }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.fillMaxWidth().padding(top = 48.dp).height(56.dp), contentAlignment = Alignment.CenterStart) {
                        IconButton(onClick = { viewModel.isSearchMode = false; viewModel.searchQuery = "" }, modifier = Modifier.padding(start = 8.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close Search", tint = Color.White)
                        }
                        TextField(
                            value = viewModel.searchQuery,
                            onValueChange = { viewModel.searchQuery = it },
                            placeholder = { Text(stringResource(R.string.search_favorites), color = GastroTextSecondary) },
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            modifier = Modifier.fillMaxWidth().padding(start = 56.dp, end = 16.dp),
                            singleLine = true
                        )
                    }
                    
                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

                    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val results = viewModel.searchResults.value
                        if (results.isEmpty() && viewModel.searchQuery.isNotBlank()) {
                            item {
                                Text(stringResource(R.string.no_matching_stores), color = GastroTextSecondary, modifier = Modifier.padding(16.dp).fillMaxWidth(), textAlign = TextAlign.Center)
                            }
                        }
                        items(results) { store ->
                            FavoriteStoreItem(
                                storeName = store.name,
                                pid = store.pid,
                                isHovering = false,
                                isDraggingStore = viewModel.isDraggingStore, // 🚀 傳入全域拖曳狀態
                                dndTarget = null,
                                onClick = { viewModel.loadStoreDetail(store.pid, store.name) }
                            )
                        }
                    }
                }
            }
        }

        if (!viewModel.isSearchMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 32.dp, start = 16.dp, end = 16.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        onClick = { viewModel.isSearchMode = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = RoundedCornerShape(28.dp),
                        color = GastroSurface,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = GastroTextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.search_favorites),
                                color = GastroTextSecondary,
                                fontSize = 16.sp
                            )
                        }
                    }

                    FloatingActionButton(
                        onClick = { viewModel.showDialog = true },
                        containerColor = GastroPrimary, 
                        contentColor = Color.Black,
                        shape = CircleShape,
                        modifier = Modifier.size(56.dp),
                        elevation = FloatingActionButtonDefaults.elevation(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add List",
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }

        if (viewModel.showDetail && viewModel.selectedStore != null) {
            ModalBottomSheet(onDismissRequest = { viewModel.showDetail = false }, sheetState = sheetState, containerColor = GastroSurface, dragHandle = null) {
                Box(modifier = Modifier.navigationBarsPadding()) {
                    StoreDetailed(store = viewModel.selectedStore!!, onClose = { viewModel.showDetail = false })
                }
            }
        }

        if (viewModel.showDialog) {
            AlertDialog(
                onDismissRequest = { viewModel.showDialog = false; viewModel.resetDialogState() },
                title = { Text(stringResource(R.string.add_category), color = Color.White, fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        TextField(
                            value = viewModel.newFolderName,
                            onValueChange = { viewModel.newFolderName = it },
                            placeholder = { Text(stringResource(R.string.category_name), color = GastroTextSecondary) },
                            colors = TextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedContainerColor = GastroSurface,
                                unfocusedContainerColor = GastroSurface,
                                focusedIndicatorColor = GastroPrimary,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        )
                        
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(stringResource(R.string.select_icon), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        LazyRow(modifier = Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(availableIcons) { iconName ->
                                val isSelected = viewModel.selectedIconName == iconName
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) GastroPrimary.copy(alpha = 0.2f) else GastroSurface)
                                        .border(if (isSelected) 1.5.dp else 0.dp, GastroPrimary, RoundedCornerShape(12.dp))
                                        .clickable { viewModel.selectedIconName = iconName },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(getIconByName(iconName), null, tint = if (isSelected) GastroPrimary else GastroTextSecondary, modifier = Modifier.size(24.dp))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(stringResource(R.string.select_color), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        LazyRow(modifier = Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(availableColors) { colorHex ->
                                val isSelected = viewModel.selectedColorHex == colorHex
                                val color = Color(android.graphics.Color.parseColor(colorHex))
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(color, CircleShape)
                                        .border(if (isSelected) 3.dp else 0.dp, Color.White, CircleShape)
                                        .clickable { viewModel.selectedColorHex = colorHex }
                                )
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { viewModel.createFolder() }) { Text(stringResource(R.string.confirm), color = GastroPrimary, fontWeight = FontWeight.Bold) } },
                dismissButton = { TextButton(onClick = { viewModel.showDialog = false; viewModel.resetDialogState() }) { Text(stringResource(R.string.cancel), color = GastroTextSecondary) } },
                containerColor = GastroBackground,
                shape = RoundedCornerShape(24.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderHeaderItem(
    folder: FavoriteFolder,
    storeCount: Int,
    isExpanded: Boolean,
    isHovering: Boolean,
    isDraggingStore: Boolean = false,
    dndTarget: DragAndDropTarget,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val density = LocalDensity.current
    val anchorWidthPx = with(density) { 80.dp.toPx() }
    var offsetX by remember { mutableStateOf(0f) }
    val animatedOffset by animateFloatAsState(targetValue = offsetX)
    val rotationAngle by animateFloatAsState(targetValue = if (isExpanded) 0f else -90f)

    // 🚀 當有店家被拖曳或懸停在資料夾上方時，強制將滑動位移歸零並禁用橫滑，徹底防止誤觸刪除按鈕
    LaunchedEffect(isHovering, isDraggingStore) {
        if (isHovering || isDraggingStore) {
            offsetX = 0f
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(12.dp)) // 🚀 關鍵修復 1：在最外層 Box 加上 Clip 切除四個直角，讓裡面露出來的按鈕永遠是圓潤的！
            .draggable(
                state = rememberDraggableState { delta ->
                    if (!isHovering && !isDraggingStore) {
                        // 🚀 加上阻尼係數：只有當往左滑的力道足夠時才允許位移，防止輕微誤觸外露
                        if (offsetX == 0f && delta > -5f) return@rememberDraggableState
                        offsetX = (offsetX + delta).coerceIn(-anchorWidthPx, 0f)
                    }
                },
                orientation = Orientation.Horizontal,
                enabled = !isHovering && !isDraggingStore,
                onDragStopped = {
                    if (!isHovering && !isDraggingStore) {
                        // 🚀 滑動停止時，如果沒有滑超過一半，瞬間彈回 0，防止殘留紅色邊界
                        offsetX = if (offsetX < -anchorWidthPx / 2) -anchorWidthPx else 0f
                    } else {
                        offsetX = 0f
                    }
                }
            )
    ) {
        // 🚀 條件隱藏渲染：只有當使用者確實向左滑動 (offsetX < 0) 時，才把紅色按鈕畫出來。
        // 這樣在平時 (offsetX == 0f) 時，底層完全沒有紅色按鈕，徹底根絕透明度穿透的問題！
        if (offsetX < 0f) {
            Box(
                modifier = Modifier.fillMaxHeight().width(80.dp).align(Alignment.CenterEnd)
                    .background(Color(0xFFFF5252), RoundedCornerShape(12.dp))
                    .clickable { onDelete() },
                contentAlignment = Alignment.Center
            ) { Text(stringResource(R.string.delete), color = Color.White, fontWeight = FontWeight.Bold) }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                .dragAndDropTarget(
                    shouldStartDragAndDrop = { it.toAndroidDragEvent().clipDescription?.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) == true },
                    target = dndTarget
                )
                .clickable { onToggle() },
            // 🚀 關鍵修復：懸停變色時，將透明度 (alpha) 從 0.1f 提高到 0.8f，或直接改為不透明色，避免底下的紅色按鈕透出來！
            color = if (isHovering) GastroPrimary.copy(alpha = 0.8f) else GastroSurface,
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = getIconByName(folder.iconName), 
                    contentDescription = null, 
                    tint = Color(android.graphics.Color.parseColor(folder.colorHex)), 
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(text = folder.name, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(text = "$storeCount", color = GastroTextSecondary, fontSize = 14.sp, modifier = Modifier.padding(end = 8.dp))
                Icon(Icons.Default.KeyboardArrowDown, null, tint = GastroTextSecondary, modifier = Modifier.rotate(rotationAngle))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoriteStoreItem(
    storeName: String,
    pid: String,
    isHovering: Boolean,
    isDraggingStore: Boolean, // 🚀 傳入全域拖曳狀態
    dndTarget: DragAndDropTarget?,
    onClick: () -> Unit,
    onDragStart: () -> Unit = {}
) {
    var isPressed by remember { mutableStateOf(false) }
    var isThisItemBeingDragged by remember { mutableStateOf(false) } // 🚀 紀錄「這張卡片自己」是否正在被拖曳

    // 🚀 動畫 1：卡片被拖曳時，平滑縮小營造「被抽離」的視覺回饋
    val scale by animateFloatAsState(
        targetValue = if (isThisItemBeingDragged) 0.5f else if (isPressed) 0.95f else 1f,
        animationSpec = if (isThisItemBeingDragged) tween(durationMillis = 150) else spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "scale"
    )
    
    // 🚀 動畫 2：卡片被拖曳時，在 150 毫秒內平滑淡出到完全透明 (0f)
    val alpha by animateFloatAsState(
        targetValue = if (isThisItemBeingDragged) 0f else 1f,
        animationSpec = tween(durationMillis = 150, easing = LinearEasing),
        label = "alpha"
    )

    // 🚀 當全域拖曳結束時，把自己的拖曳狀態重置
    LaunchedEffect(isDraggingStore) {
        if (!isDraggingStore) {
            isThisItemBeingDragged = false
            isPressed = false
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp, horizontal = 8.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                // 🚀 套用剛才算好的平滑透明度動畫
                this.alpha = alpha 
            }
            .dragAndDropSource(block = {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        try {
                            awaitRelease()
                        } finally {
                            isPressed = false
                        }
                    },
                    onTap = { onClick() },
                    onLongPress = {
                        isThisItemBeingDragged = true // 🚀 標記自己正在被拖曳（隱藏原實體）
                        onDragStart()
                        startTransfer(
                            DragAndDropTransferData(
                                ClipData.newPlainText("pid", pid)
                            )
                        )
                    }
                )
            }),
        color = if (isHovering) GastroPrimary.copy(alpha = 0.05f) else GastroSurface.copy(alpha = 0.5f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = storeName, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
    }
}
