package com.example.ksuapp.Store_Data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.rememberAsyncImagePainter
import com.example.ksuapp.Database.GastroBotDatabase
import com.example.ksuapp.FavoritePage.FavoriteManager
import com.example.ksuapp.R
import com.example.ksuapp.ChatPage.bouncyClick
import com.example.ksuapp.ui.theme.*
import kotlinx.coroutines.launch
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StoreDetailed(
    store: StoreDetail,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    
    val showStickyTitle by remember {
        derivedStateOf { scrollState.value > 100 }
    }

    val currentDayOfWeek = remember {
        val calendar = Calendar.getInstance()
        when (calendar.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "星期一"
            Calendar.TUESDAY -> "星期二"
            Calendar.WEDNESDAY -> "星期三"
            Calendar.THURSDAY -> "星期四"
            Calendar.FRIDAY -> "星期五"
            Calendar.SATURDAY -> "星期六"
            Calendar.SUNDAY -> "星期日"
            else -> ""
        }
    }

    val dao = remember(context) { GastroBotDatabase.getDatabase(context).favoriteDao() }
    val isFavorited by dao.isStoreFavorited(store.pid).collectAsState(initial = false)

    var showActionMenu by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.92f).background(GastroBackground)) {
        
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(64.dp))

            // 🚀 店家名稱、類別與價格區間
            Text(store.name, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            if (store.description.isNotBlank() || store.priceLevel.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    if (store.description.isNotBlank()) {
                        Text(
                            text = store.description,
                            color = GastroPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (store.priceLevel.isNotBlank()) {
                        Text(
                            text = (if (store.description.isNotBlank()) "  •  " else "") + store.priceLevel,
                            color = GastroTextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                RatingRow(rating = store.rating, tint = Color(0xFFFFC107))
                if (store.distance.isNotBlank() && store.distance != "-") {
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "•  " + store.distance, 
                        color = GastroTextSecondary, 
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            StorePhotoRow(photos = store.photos)
            
            Spacer(modifier = Modifier.height(32.dp))
            
            // 🚀 資訊卡片區
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = GastroSurface),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Column(Modifier.padding(vertical = 8.dp)) {
                    InfoRow(Icons.Default.Place, store.address, Color.White) {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(store.map_url.ifBlank { "geo:0,0?q=${store.address}" })))
                    }
                    InfoRow(Icons.Default.Phone, store.phone, Color.White) {
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${store.phone}")))
                    }
                    
                    if (store.website.isNotBlank() && 
                        store.website != "未知" && 
                        store.website != "無" && 
                        store.website.lowercase() != "nan") {
                        val displayWebsite = store.website
                            .replace("https://", "")
                            .replace("http://", "")
                            .split("/")
                            .firstOrNull() ?: ""

                        InfoRow(Icons.Default.Language, displayWebsite, Color.White) {
                            val webUri = if (store.website.startsWith("http")) store.website else "https://${store.website}"
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(webUri)))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            
            // 🚀 營業時間卡片
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = GastroSurface),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Schedule, null, tint = GastroTextSecondary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.opening_hours), 
                            color = Color.White, 
                            fontSize = 15.sp, 
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    if (store.openingHours.isNotEmpty()) {
                        store.openingHours.forEach { (day, time) ->
                            val isToday = day.contains(currentDayOfWeek) && currentDayOfWeek.isNotEmpty()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isToday) GastroPrimary.copy(alpha = 0.1f) else Color.Transparent)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = day,
                                    color = if (isToday) GastroPrimary else GastroTextSecondary,
                                    fontSize = 14.sp,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                                )
                                Text(
                                    text = time,
                                    color = if (isToday) Color.White else GastroTextSecondary,
                                    fontSize = 14.sp,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.no_opening_hours), 
                            color = GastroTextSecondary, 
                            fontSize = 14.sp
                        )
                    }
                }
            }

            if (store.facilityTags.isNotEmpty()) {
                SectionHeader(stringResource(R.string.service_tags))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    store.facilityTags.forEach { TagItem(it, Color(0xFF2D323F), Color(0xFF8E99FF)) }
                }
            }

            if (store.attributesTags.isNotEmpty()) {
                SectionHeader(stringResource(R.string.food_category_tags))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    store.attributesTags.forEach { TagItem(it, GastroPrimary.copy(alpha = 0.12f), GastroPrimary) }
                }
            }
            Spacer(modifier = Modifier.height(120.dp))
        }

        // 🚀 頂部拖桿與黏性店名標題
        Surface(
            modifier = Modifier.fillMaxWidth().height(60.dp),
            color = GastroSurface.copy(alpha = if (showStickyTitle) 0.95f else 0f)
        ) {
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .padding(top = 10.dp)
                        .width(40.dp)
                        .height(4.dp)
                        .background(Color.White.copy(0.2f), CircleShape)
                        .align(Alignment.TopCenter)
                )

                AnimatedVisibility(
                    visible = showStickyTitle,
                    enter = fadeIn() + slideInVertically { -it / 2 },
                    exit = fadeOut() + slideOutVertically { -it / 2 },
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Text(
                        text = store.name,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 48.dp, end = 48.dp, top = 8.dp)
                    )
                }
            }
        }

        // 🚀 懸浮操作按鈕
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 32.dp, end = 24.dp)
                .navigationBarsPadding(),
            contentAlignment = Alignment.BottomEnd
        ) {
            Column(horizontalAlignment = Alignment.End) {
                AnimatedVisibility(
                    visible = showActionMenu,
                    enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
                ) {
                    Card(
                        modifier = Modifier.padding(bottom = 16.dp).width(56.dp),
                        shape = CircleShape,
                        colors = CardDefaults.cardColors(containerColor = GastroSurface),
                        elevation = CardDefaults.cardElevation(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            IconButton(onClick = {
                                showActionMenu = false
                                val shareLink = "https://gastrobot.com/share?pid=${store.pid}&name=${store.name}"
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, "我推薦 GastroBot 上的這間店：${store.name}\n$shareLink")
                                    type = "text/plain"
                                }
                                val shareIntent = Intent.createChooser(sendIntent, "分享 ${store.name}")
                                context.startActivity(shareIntent)
                            }) {
                                Icon(Icons.Default.Share, "Share", tint = Color.White, modifier = Modifier.size(24.dp))
                            }
                            IconButton(onClick = {
                                scope.launch {
                                    if (isFavorited) FavoriteManager.removeFavorite(context, store.pid)
                                    else FavoriteManager.addFavorite(context, store.pid, store.name)
                                }
                            }) {
                                Icon(
                                    imageVector = if (isFavorited) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    contentDescription = "Favorite",
                                    tint = if (isFavorited) Color(0xFFFF5252) else Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }

                FloatingActionButton(
                    onClick = { showActionMenu = !showActionMenu },
                    containerColor = if (showActionMenu) GastroPrimary else GastroSurface,
                    contentColor = Color.White,
                    shape = CircleShape,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 12.dp)
                ) {
                    Icon(
                        imageVector = if (showActionMenu) Icons.Default.Close else Icons.Default.MoreVert,
                        contentDescription = "More",
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 32.dp, bottom = 14.dp))
}

@Composable
private fun TagItem(text: String, bgColor: Color, textColor: Color) {
    Surface(color = bgColor, shape = RoundedCornerShape(10.dp)) {
        Text(text, color = textColor, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
    }
}

@Composable
private fun InfoRow(icon: ImageVector, value: String, valueColor: Color, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = Color.White.copy(alpha = 0.04f),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(0.5.dp, Color.White.copy(alpha = 0.08f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .bouncyClick { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = value, 
                color = valueColor, 
                fontSize = 14.sp, 
                fontWeight = FontWeight.Medium, 
                lineHeight = 22.sp,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun RatingRow(rating: Double, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        repeat(5) { i -> Icon(if (i < rating.toInt()) Icons.Filled.Star else Icons.Filled.StarBorder, null, tint = tint, modifier = Modifier.size(16.dp)) }
        Spacer(modifier = Modifier.width(6.dp))
        Text(String.format("%.1f", rating), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun StorePhotoRow(photos: List<String>) {
    if (photos.isEmpty()) return
    var previewIndex by remember { mutableStateOf<Int?>(null) }

    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(horizontal = 0.dp)
    ) {
        itemsIndexed(photos) { index, url ->
            Box(
                modifier = Modifier
                    .size(105.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .pointerInput(Unit) { detectTapGestures(onTap = { previewIndex = index }) }
            ) {
                Image(
                    painter = rememberAsyncImagePainter(url),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    previewIndex?.let { index ->
        FullscreenPhotoViewer(
            photos = photos,
            initialIndex = index,
            onDismiss = { previewIndex = null }
        )
    }
}

@Composable
fun ZoomableImage(
    photoUrl: String,
    contentDescription: String?,
    onTapToDismiss: () -> Unit,
    onZoomChanged: (Boolean) -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(scale) {
        onZoomChanged(scale > 1.05f)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1.05f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                            offset = Offset.Zero
                        }
                    },
                    onTap = {
                        if (scale <= 1.05f) {
                            onTapToDismiss()
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    var zoom = 1f
                    var pan = Offset.Zero
                    var pastTouchSlop = false
                    val touchSlop = viewConfiguration.touchSlop

                    do {
                        val event = awaitPointerEvent()
                        val canceled = event.changes.any { it.isConsumed }

                        if (!canceled) {
                            val pointerCount = event.changes.size

                            // 🚀 關鍵 1：只有當「雙指捏合」或「圖片已被放大」時，才攔截變換手勢
                            if (pointerCount > 1 || scale > 1.05f) {
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()

                                if (!pastTouchSlop) {
                                    zoom *= zoomChange
                                    pan += panChange
                                    val panMotion = pan.getDistance()
                                    if (zoom != 1f || panMotion > touchSlop) {
                                        pastTouchSlop = true
                                    }
                                }

                                if (pastTouchSlop) {
                                    if (zoomChange != 1f || panChange != Offset.Zero) {
                                        val newScale = (scale * zoomChange).coerceIn(1f, 4.5f)
                                        scale = newScale
                                        if (scale > 1f) {
                                            offset += panChange
                                        } else {
                                            offset = Offset.Zero
                                        }
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            }
                            // 🚀 關鍵 2：當圖片為 1.0x 且單指滑動時，不 Consume 事件，手勢完全釋放給外層 HorizontalPager 順暢切換照片！
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = rememberAsyncImagePainter(model = photoUrl),
            contentDescription = contentDescription,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                },
            contentScale = ContentScale.FillWidth
        )
    }
}

@Composable
fun FullscreenPhotoViewer(
    photos: List<String>,
    initialIndex: Int,
    onDismiss: () -> Unit
) {
    if (photos.isEmpty()) return
    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(0, photos.size - 1),
        pageCount = { photos.size }
    )
    var isZoomed by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState.currentPage) {
        isZoomed = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.95f))
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !isZoomed,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                ZoomableImage(
                    photoUrl = photos[page],
                    contentDescription = "Photo ${page + 1}",
                    onTapToDismiss = onDismiss,
                    onZoomChanged = { zoomed -> isZoomed = zoomed }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${photos.size}",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
