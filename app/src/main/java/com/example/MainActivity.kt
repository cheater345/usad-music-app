package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.data.entity.TrackEntity
import com.example.media.PlaybackState
import com.example.ui.viewmodel.MusicViewModel
import java.io.File
import java.util.*

// Design Tokens (Geometric Balance theme)
val SlateBackground = Color(0xFF1C1B1F)         // Warm, dark charcoal slate
val SlateCard = Color(0xFF2B2930)               // Symmetrical medium purple/charcoal sheet
val EmeraldGlow = Color(0xFFD0BCFF)             // Geometric Pastel Lavender
val AmberWarning = Color(0xFFFFB300)            // High fidelity gold audio
val DarkMuted = Color(0xFFCAC4D0)               // Muted lavender/gray caption
val WhiteIce = Color(0xFFE6E1E5)                // Radiant gray-white display head
val VioletAccent = Color(0xFF381E72)            // Symmetrical deep violet backing
val GeometBacking = Color(0xFF49454F)           // Geometric container dark tone

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            USADAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = SlateBackground
                ) {
                    USADMainScreen()
                }
            }
        }
    }
}

@Composable
fun USADAppTheme(content: @Composable () -> Unit) {
    val darkColors = darkColorScheme(
        primary = EmeraldGlow,
        onPrimary = Color.Black,
        background = SlateBackground,
        onBackground = WhiteIce,
        surface = SlateCard,
        onSurface = WhiteIce
    )

    MaterialTheme(
        colorScheme = darkColors,
        typography = Typography(
            titleLarge = androidx.compose.ui.text.TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp
            )
        ),
        content = content
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun USADMainScreen(viewModel: MusicViewModel = viewModel()) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(0) } // 0 = Home/Discover, 1 = Library/Downloads
    var showFullPlayer by remember { mutableStateOf(false) }
    var showCustomStreamDialog by remember { mutableStateOf(false) }

    // Observers
    val currentTrack by viewModel.currentPlayingTrack.collectAsState()
    val playingState by viewModel.playbackState.collectAsState()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("main_scaffold"),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SlateBackground,
                    titleContentColor = WhiteIce
                ),
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "USAD",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 2.sp
                                    ),
                                    color = EmeraldGlow,
                                    modifier = Modifier.testTag("app_logo")
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = EmeraldGlow.copy(alpha = 0.15f)),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier.border(0.5.dp, EmeraldGlow, RoundedCornerShape(4.dp))
                                ) {
                                    Text(
                                        text = "FREE & AD-FREE",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldGlow,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Universal Stream & Download",
                                fontSize = 10.sp,
                                color = DarkMuted
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))

                        // Custom audio stream adder
                        IconButton(
                            onClick = { showCustomStreamDialog = true },
                            modifier = Modifier
                                .testTag("add_custom_button")
                                .minimumInteractiveComponentSize(),
                            colors = IconButtonDefaults.iconButtonColors(contentColor = EmeraldGlow)
                        ) {
                            Icon(Icons.Filled.AddLink, contentDescription = "Add custom link stream")
                        }
                    }
                }
            )
        },
        bottomBar = {
            BottomNavigationBar(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f)) {
                    when (selectedTab) {
                        0 -> DiscoverScreen(viewModel = viewModel)
                        1 -> LibraryScreen(viewModel = viewModel)
                    }
                }

                // Spacing block before persistent mini-player
                Spacer(modifier = Modifier.height(if (currentTrack != null) 72.dp else 0.dp))
            }

            // Global bottom floating persistent mini player
            AnimatedVisibility(
                visible = currentTrack != null,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp, start = 8.dp, end = 8.dp)
            ) {
                currentTrack?.let { track ->
                    MiniPlayer(
                        track = track,
                        playingState = playingState,
                        onPlayPauseToggle = { viewModel.togglePlayPause() },
                        onNextClick = { viewModel.playNext() },
                        onMiniPlayerClick = { showFullPlayer = true },
                        progressPercentage = run {
                            val pos = viewModel.currentPosition.collectAsState().value
                            val dur = viewModel.duration.collectAsState().value
                            if (dur > 0) pos.toFloat() / dur.toFloat() else 0f
                        }
                    )
                }
            }
        }
    }

    // Full Screen Immersive Player Overlay
    if (showFullPlayer && currentTrack != null) {
        ImmersiveBigPlayer(
            track = currentTrack!!,
            viewModel = viewModel,
            onClose = { showFullPlayer = false }
        )
    }

    // Add Custom Stream Source Dialog
    if (showCustomStreamDialog) {
        AddCustomStreamDialog(
            onDismiss = { showCustomStreamDialog = false },
            onAddTrack = { name, artist, album, url ->
                viewModel.addCustomTrack(name, artist, album, url)
                Toast.makeText(context, "Added custom audio stream!", Toast.LENGTH_SHORT).show()
                showCustomStreamDialog = false
            }
        )
    }
}

@Composable
fun BottomNavigationBar(selectedTab: Int, onTabSelected: (Int) -> Unit) {
    NavigationBar(
        containerColor = SlateCard,
        contentColor = WhiteIce,
        windowInsets = WindowInsets.navigationBars,
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(24.dp))
            .border(1.dp, VioletAccent.copy(alpha = 0.25f), RoundedCornerShape(24.dp))
    ) {
        NavigationBarItem(
            selected = selectedTab == 0,
            onClick = { onTabSelected(0) },
            icon = { Icon(Icons.Filled.Explore, contentDescription = "Discover") },
            label = { Text("Discover", fontSize = 10.sp, fontWeight = FontWeight.Medium) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = VioletAccent,
                selectedTextColor = EmeraldGlow,
                indicatorColor = EmeraldGlow,
                unselectedIconColor = DarkMuted,
                unselectedTextColor = DarkMuted
            ),
            modifier = Modifier.testTag("tab_discover")
        )
        NavigationBarItem(
            selected = selectedTab == 1,
            onClick = { onTabSelected(1) },
            icon = { Icon(Icons.Outlined.List, contentDescription = "Library") },
            label = { Text("Library & Down", fontSize = 10.sp, fontWeight = FontWeight.Medium) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = VioletAccent,
                selectedTextColor = EmeraldGlow,
                indicatorColor = EmeraldGlow,
                unselectedIconColor = DarkMuted,
                unselectedTextColor = DarkMuted
            ),
            modifier = Modifier.testTag("tab_library")
        )
    }
}

// FORMAT TIME HELPER
fun formatDuration(ms: Long): String {
    val sec = (ms / 1000) % 60
    val min = (ms / 1000) / 60
    return String.format(Locale.getDefault(), "%d:%02d", min, sec)
}

// MINI AUDIO PLAYER
@Composable
fun MiniPlayer(
    track: TrackEntity,
    playingState: PlaybackState,
    progressPercentage: Float,
    onPlayPauseToggle: () -> Unit,
    onNextClick: () -> Unit,
    onMiniPlayerClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .shadow(12.dp, RoundedCornerShape(12.dp))
            .clickable { onMiniPlayerClick() }
            .testTag("mini_player"),
        colors = CardDefaults.cardColors(containerColor = SlateCard),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Live micro progress bar at the very top of player card
            LinearProgressIndicator(
                progress = { progressPercentage.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = EmeraldGlow,
                trackColor = Color.Transparent
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Cover Art / Gradient Thumbnail
                AlbumArtThumbnail(imageUrl = track.imageUrl, title = track.title, size = 44)

                Spacer(modifier = Modifier.width(12.dp))

                // Metadata block
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = WhiteIce,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (track.isDownloaded) {
                            Icon(
                                imageVector = Icons.Filled.OfflinePin,
                                contentDescription = "Offline",
                                tint = EmeraldGlow,
                                modifier = Modifier
                                    .size(12.dp)
                                    .padding(end = 2.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Wifi,
                                contentDescription = "Streaming",
                                tint = EmeraldGlow,
                                modifier = Modifier
                                    .size(12.dp)
                                    .padding(end = 2.dp)
                            )
                        }
                        Text(
                            text = track.artist,
                            fontSize = 11.sp,
                            color = DarkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (playingState == PlaybackState.BUFFERING) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .size(24.dp)
                            .padding(4.dp),
                        color = EmeraldGlow,
                        strokeWidth = 2.dp
                    )
                } else {
                    IconButton(
                        onClick = onPlayPauseToggle,
                        modifier = Modifier
                            .testTag("mini_play_pause")
                            .minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = if (playingState == PlaybackState.PLAYING) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = "Play/Pause shortcut",
                            tint = EmeraldGlow,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onNextClick,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = "Skip track",
                        tint = WhiteIce,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

// DISCOVER SECTION (Home Screen Tab)
@Composable
fun DiscoverScreen(viewModel: MusicViewModel) {
    val searchResults by viewModel.searchResults.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isSearchingAI by viewModel.isSearchingAI.collectAsState()
    val allTracks by viewModel.allTracks.collectAsState()
    val downloadingProgress by viewModel.downloadingProgress.collectAsState()

    var customAIPrompt by remember { mutableStateOf("") }
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("discover_scroll_column")
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {

        // Futuristic AI DJ Explorer Section
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateCard),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        BorderStroke(
                            1.dp,
                            Brush.linearGradient(listOf(EmeraldGlow.copy(alpha = 0.5f), Color.Transparent))
                        ), RoundedCornerShape(16.dp)
                    )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.AutoAwesome,
                            contentDescription = "AI DJ Mode",
                            tint = EmeraldGlow,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Smart AI DJ Discoveries",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = WhiteIce
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Tell USAD what you want to hear (mood, activity, theme, or genre) and Gemini will fetch or create bespoke 320kbps streams for you to download for free.",
                        fontSize = 11.sp,
                        color = DarkMuted
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = customAIPrompt,
                        onValueChange = { customAIPrompt = it },
                        placeholder = { Text("e.g. Chill synth beats to code to", fontSize = 13.sp, color = DarkMuted) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_prompt_input"),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = Color.White),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = EmeraldGlow,
                            unfocusedBorderColor = DarkMuted.copy(alpha = 0.5f)
                        ),
                        trailingIcon = {
                            if (customAIPrompt.isNotEmpty()) {
                                IconButton(onClick = { customAIPrompt = "" }) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Clear", tint = DarkMuted)
                                }
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            if (customAIPrompt.trim().isEmpty()) {
                                Toast.makeText(context, "Please enter a mood prompt!", Toast.LENGTH_SHORT).show()
                            } else {
                                viewModel.askAIDJ(customAIPrompt)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGlow, contentColor = Color.Black),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("ai_discover_submit")
                    ) {
                        Text("Ask AI DJ Recommendations", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
        }

        // Search Results or Recommendation section
        if (searchQuery.isNotEmpty() || isSearchingAI) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (isSearchingAI) "AI DJ is thinking..." else "Search Results",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = EmeraldGlow
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    if (searchQuery.isNotEmpty() && !isSearchingAI) {
                        TextButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                            Text("Clear", color = DarkMuted, fontSize = 12.sp)
                        }
                    }
                }
            }

            if (isSearchingAI) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = EmeraldGlow)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Gemini is composing custom stream references...", fontSize = 11.sp, color = DarkMuted)
                    }
                }
            } else if (searchResults.isEmpty()) {
                item {
                    Text(
                        text = "No tracks match your search. Type custom prompts to summon AI Music recommendations!",
                        fontSize = 12.sp,
                        color = DarkMuted,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            } else {
                items(searchResults) { track ->
                    SongListRow(
                        track = track,
                        onPlayClick = { viewModel.playTrack(track, searchResults) },
                        onFavoriteToggle = { viewModel.toggleFavorite(track) },
                        onDownloadClick = { viewModel.downloadTrack(track) },
                        onDeleteDownload = { viewModel.deleteDownload(track) },
                        downloadPercent = downloadingProgress[track.id]
                    )
                }
            }
        }

        // Main Curated Catalogue Library
        item {
            Text(
                text = "Curated High-Quality Catalogue",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = WhiteIce,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(allTracks.filter { it.id.startsWith("preset_") }) { track ->
                    CuratedCardItem(
                        track = track,
                        onCardPlay = { viewModel.playTrack(track, allTracks.filter { it.id.startsWith("preset_") }) }
                    )
                }
            }
        }

        // All Songs Available locally
        item {
            Text(
                text = "All Music Index",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = WhiteIce,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        if (allTracks.isEmpty()) {
            item {
                Text(text = "Initializing library...", color = DarkMuted, fontSize = 12.sp)
            }
        } else {
            items(allTracks) { track ->
                SongListRow(
                    track = track,
                    onPlayClick = { viewModel.playTrack(track, allTracks) },
                    onFavoriteToggle = { viewModel.toggleFavorite(track) },
                    onDownloadClick = { viewModel.downloadTrack(track) },
                    onDeleteDownload = { viewModel.deleteDownload(track) },
                    downloadPercent = downloadingProgress[track.id]
                )
            }
        }
    }
}

// HORIZONTAL CARD FOR PRESET SEED MUSIC MUSIC
@Composable
fun CuratedCardItem(track: TrackEntity, onCardPlay: () -> Unit) {
    Card(
        modifier = Modifier
            .width(140.dp)
            .clickable { onCardPlay() },
        colors = CardDefaults.cardColors(containerColor = SlateCard),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            // Creative Album Cover Shape
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                SlateBackground,
                                Color(track.id.hashCode() or 0xFF000000.toInt())
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Overlay text initials
                Text(
                    text = track.title.take(1).uppercase(),
                    color = EmeraldGlow,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black
                )

                // Vinyl disk subtle visual overlay
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(2.dp, Color.Black.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = track.title,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = WhiteIce,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                fontSize = 11.sp,
                color = DarkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// LIBRARY SCREEN SECTOR
@Composable
fun LibraryScreen(viewModel: MusicViewModel) {
    val downloadedTracks by viewModel.downloadedTracks.collectAsState()
    val favoriteTracks by viewModel.favoriteTracks.collectAsState()
    val downloadingProgress by viewModel.downloadingProgress.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("library_scroll_column")
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {

        // Download Indicator Header
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateCard),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CloudDownload,
                        contentDescription = "Downloads",
                        tint = EmeraldGlow,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "Offline Music Mode",
                            fontWeight = FontWeight.Bold,
                            color = WhiteIce,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "${downloadedTracks.size} high-fidelity tracks saved inside local storage, playing with zero ads and zero data usage.",
                            color = DarkMuted,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // Offline downloads list
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.OfflinePin, contentDescription = "Saved offline", tint = EmeraldGlow, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Downloaded Free Music",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = WhiteIce
                )
            }
        }

        if (downloadedTracks.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SlateCard.copy(alpha = 0.5f))
                ) {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.QueueMusic, contentDescription = "Empty downloads", tint = DarkMuted, modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Your offline vault is empty.",
                                color = DarkMuted,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Click the download button on any song to save it permanently for free.",
                                color = DarkMuted.copy(alpha = 0.7f),
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        } else {
            items(downloadedTracks) { track ->
                SongListRow(
                    track = track,
                    onPlayClick = { viewModel.playTrack(track, downloadedTracks) },
                    onFavoriteToggle = { viewModel.toggleFavorite(track) },
                    onDownloadClick = { viewModel.downloadTrack(track) },
                    onDeleteDownload = { viewModel.deleteDownload(track) },
                    downloadPercent = downloadingProgress[track.id]
                )
            }
        }

        // Favorites index
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                Icon(Icons.Filled.Favorite, contentDescription = "Favorites", tint = Color.Red, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Favorite Tracks",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = WhiteIce
                )
            }
        }

        if (favoriteTracks.isEmpty()) {
            item {
                Text(
                    text = "No songs added to favorites yet.",
                    fontSize = 12.sp,
                    color = DarkMuted,
                    modifier = Modifier.padding(bottom = 24.dp)
                )
            }
        } else {
            items(favoriteTracks) { track ->
                SongListRow(
                    track = track,
                    onPlayClick = { viewModel.playTrack(track, favoriteTracks) },
                    onFavoriteToggle = { viewModel.toggleFavorite(track) },
                    onDownloadClick = { viewModel.downloadTrack(track) },
                    onDeleteDownload = { viewModel.deleteDownload(track) },
                    downloadPercent = downloadingProgress[track.id]
                )
            }
        }
    }
}

// GORGEOUS SYSTEM ROW REPRESENTATION FOR INDIVIDUAL SONG ITEMS
@Composable
fun SongListRow(
    track: TrackEntity,
    onPlayClick: () -> Unit,
    onFavoriteToggle: () -> Unit,
    onDownloadClick: () -> Unit,
    onDeleteDownload: () -> Unit,
    downloadPercent: Int?
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPlayClick() }
            .testTag("song_row_${track.id}"),
        colors = CardDefaults.cardColors(containerColor = SlateCard.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Compact thumbnail
            AlbumArtThumbnail(imageUrl = track.imageUrl, title = track.title, size = 48)

            Spacer(modifier = Modifier.width(12.dp))

            // Metadata info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    fontWeight = FontWeight.Bold,
                    color = WhiteIce,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    fontSize = 11.sp,
                    color = DarkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Controls suite
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Favorite Toggle
                IconButton(
                    onClick = onFavoriteToggle,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (track.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Favorite track",
                        tint = if (track.isFavorite) Color.Red else DarkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Download/Delete state switch
                when {
                    downloadPercent != null -> {
                        // Under progress download
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(36.dp)) {
                            CircularProgressIndicator(
                                progress = { downloadPercent / 100f },
                                color = EmeraldGlow,
                                trackColor = DarkMuted.copy(alpha = 0.3f),
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "$downloadPercent%",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldGlow
                            )
                        }
                    }
                    track.isDownloaded -> {
                        // Already downloaded, allow deleting to free slot
                        IconButton(
                            onClick = onDeleteDownload,
                            modifier = Modifier
                                .testTag("delete_download_${track.id}")
                                .minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Delete downloaded file offline",
                                tint = EmeraldGlow,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    else -> {
                        // Cloud-hosted online streaming, click to download
                        IconButton(
                            onClick = onDownloadClick,
                            modifier = Modifier
                                .testTag("download_button_${track.id}")
                                .minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = "Download song free",
                                tint = WhiteIce,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// UTILITY COMPOSABLE ALBUM AVATARS
@Composable
fun AlbumArtThumbnail(imageUrl: String?, title: String, size: Int) {
    if (imageUrl != null && imageUrl.startsWith("http")) {
        AsyncImage(
            model = imageUrl,
            contentDescription = "Cover for $title",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(SlateBackground)
        )
    } else {
        // Dynamic Minimalist Initial Box mapping ID hashcode to a colorful sleek gradient brush
        Box(
            modifier = Modifier
                .size(size.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(title.hashCode() or 0xFF000000.toInt()).copy(alpha = 0.7f),
                            SlateBackground
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                title.take(1).uppercase(),
                color = EmeraldGlow,
                fontWeight = FontWeight.Bold,
                fontSize = (size / 3).sp
            )
        }
    }
}

// FULL IMMERSIVE FLOATING PLAYER OVERLAY (A Gorgeous sliding panel featuring high-fidelity Geometric Balance)
@Composable
fun ImmersiveBigPlayer(
    track: TrackEntity,
    viewModel: MusicViewModel,
    onClose: () -> Unit
) {
    val currentPositionLocal by viewModel.currentPosition.collectAsState()
    val totalDurationLocal by viewModel.duration.collectAsState()
    val playingStateLocal by viewModel.playbackState.collectAsState()
    val downloadingProgressLocal by viewModel.downloadingProgress.collectAsState()

    var userSliderValue by remember { mutableStateOf<Float?>(null) }
    var scaleAnimationState by remember { mutableStateOf(1f) }

    // Breathing pulse scale when audio is active
    LaunchedEffect(playingStateLocal) {
        if (playingStateLocal == PlaybackState.PLAYING) {
            animate(
                initialValue = 1f,
                targetValue = 1.04f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1800, easing = EaseInOutSine),
                    repeatMode = RepeatMode.Reverse
                )
            ) { val1, _ ->
                scaleAnimationState = val1
            }
        } else {
            scaleAnimationState = 1f
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateBackground)
            .testTag("immersive_player_background")
    ) {
        // Outer glowing canvas background representing real luminous ambient geometric depth
        Canvas(modifier = Modifier.fillMaxSize()) {
            val colorGlow = Color(track.title.hashCode() or 0xFF000000.toInt()).copy(alpha = 0.15f)
            drawCircle(
                color = colorGlow,
                radius = size.width * 0.9f,
                center = androidx.compose.ui.geometry.Offset(size.width / 2, size.height / 3),
                alpha = 0.6f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // DRAG HANDLE / NOW PLAYING SYMMETRICAL HEADER
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 28.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Filled.ExpandMore,
                        contentDescription = "Minimize player",
                        tint = WhiteIce,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "NOW PLAYING",
                        style = androidx.compose.ui.text.TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 2.sp,
                            color = DarkMuted
                        )
                    )
                    Text(
                        text = track.album.ifEmpty { "USAD Original" },
                        style = androidx.compose.ui.text.TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp,
                            color = WhiteIce
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = { /* More choices */ }) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "More details",
                        tint = WhiteIce,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1.2f))

            // FLAGSHIP GEOMETRIC BALANCE VISUAL ART CENTERPIECE (Symmetrical Card, Rounded-[32px])
            Box(
                modifier = Modifier
                    .size(280.dp)
                    .shadow(24.dp, RoundedCornerShape(32.dp))
                    .clip(RoundedCornerShape(32.dp))
                    .background(GeometBacking)
                    .testTag("geometric_art_container"),
                contentAlignment = Alignment.Center
            ) {
                // Symmetrical gradient layer from [#D0BCFF] to [#381E72]
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(EmeraldGlow, VioletAccent)
                            )
                        )
                )

                // Central high-contrast circular graphic ring
                Box(
                    modifier = Modifier
                        .size(128.dp)
                        .border(4.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = "Waveform graphic",
                        tint = Color.White.copy(alpha = 0.45f),
                        modifier = Modifier.size(64.dp)
                    )
                }

                // If cover art exists, place inside a sleek central circular frame insert!
                if (track.imageUrl != null && track.imageUrl.startsWith("http")) {
                    AsyncImage(
                        model = track.imageUrl,
                        contentDescription = "Cover preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .border(2.dp, Color.White, CircleShape)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // LEFT ALIGNED METADATA BLOCK WITH RIGHT ACTION VIOLET DOWNLOAD BUTTON
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        fontWeight = FontWeight.Bold,
                        style = androidx.compose.ui.text.TextStyle(
                            fontSize = 25.sp,
                            letterSpacing = (-0.5).sp,
                            color = WhiteIce
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        style = androidx.compose.ui.text.TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = EmeraldGlow // Pastel lavender Accent
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Symmetrical Interactive Circle Action button
                val progress = downloadingProgressLocal[track.id]
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(start = 12.dp)
                ) {
                    when {
                        progress != null -> {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(VioletAccent)
                            ) {
                                CircularProgressIndicator(
                                    progress = { progress / 100f },
                                    color = EmeraldGlow,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        track.isDownloaded -> {
                            FilledIconButton(
                                onClick = { viewModel.deleteDownload(track) },
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = VioletAccent,
                                    contentColor = EmeraldGlow
                                ),
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.OfflinePin,
                                    contentDescription = "Offline download file menu",
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        else -> {
                            FilledIconButton(
                                onClick = { viewModel.downloadTrack(track) },
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = VioletAccent,
                                    contentColor = EmeraldGlow
                                ),
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = "Start offline stream download",
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // GEOMETRIC TRACK SLIDER PROGRESS
            val currentPosFloat = currentPositionLocal.toFloat()
            val totalDurFloat = totalDurationLocal.toFloat()
            val finalPosToShow = userSliderValue ?: currentPosFloat

            Slider(
                value = if (totalDurFloat > 0) finalPosToShow.coerceIn(0f, totalDurFloat) else 0f,
                onValueChange = { userSliderValue = it },
                onValueChangeFinished = {
                    userSliderValue?.let {
                        viewModel.seekTo(it.toLong())
                    }
                    userSliderValue = null
                },
                valueRange = 0f..(if (totalDurFloat > 0) totalDurFloat else 1f),
                colors = SliderDefaults.colors(
                    thumbColor = EmeraldGlow,
                    activeTrackColor = EmeraldGlow,
                    inactiveTrackColor = GeometBacking,
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Text(
                    text = formatDuration(finalPosToShow.toLong()),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = DarkMuted
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = formatDuration(totalDurationLocal),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = DarkMuted
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Symmetrical Geometric Play controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                var isShuffleActive by remember { mutableStateOf(false) }
                IconButton(onClick = { isShuffleActive = !isShuffleActive }) {
                    Icon(
                        imageVector = Icons.Filled.Shuffle,
                        contentDescription = "Shuffle modes",
                        tint = if (isShuffleActive) EmeraldGlow else DarkMuted,
                        modifier = Modifier.size(24.dp)
                    )
                }

                IconButton(onClick = { viewModel.playPrevious() }) {
                    Icon(
                        imageVector = Icons.Filled.SkipPrevious,
                        contentDescription = "Previous song",
                        tint = WhiteIce,
                        modifier = Modifier.size(32.dp)
                    )
                }

                // FLAGGED CONTROLS SQUIRCLE PLAY BUTTON (rounded-28px bg-[#D0BCFF] text-[#381E72] shadow-xl)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(80.dp)
                ) {
                    FilledIconButton(
                        onClick = { viewModel.togglePlayPause() },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = EmeraldGlow,
                            contentColor = VioletAccent
                        ),
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier
                            .size(76.dp)
                            .shadow(12.dp, RoundedCornerShape(28.dp))
                    ) {
                        Icon(
                            imageVector = if (playingStateLocal == PlaybackState.PLAYING) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = "Play toggle",
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    if (playingStateLocal == PlaybackState.BUFFERING) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(82.dp),
                            color = EmeraldGlow,
                            strokeWidth = 3.dp
                        )
                    }
                }

                IconButton(onClick = { viewModel.playNext() }) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = "Next song",
                        tint = WhiteIce,
                        modifier = Modifier.size(32.dp)
                    )
                }

                var isRepeatActive by remember { mutableStateOf(false) }
                IconButton(onClick = { isRepeatActive = !isRepeatActive }) {
                    Icon(
                        imageVector = Icons.Filled.Repeat,
                        contentDescription = "Repeat modes",
                        tint = if (isRepeatActive) EmeraldGlow else DarkMuted,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1.2f))
        }
    }
}

// MANUALLY ADD CUSTOM STREAMS CONTAINER DIALOG
@Composable
fun AddCustomStreamDialog(
    onDismiss: () -> Unit,
    onAddTrack: (String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var album by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }

    var titleError by remember { mutableStateOf(false) }
    var urlError by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SlateCard),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Add Custom High-Quality Stream",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = EmeraldGlow
                )
                Text(
                    text = "Paste any direct streaming Audio URL (MP3/AAC/Ogg) below to instantly start playing and downloading it offline permanently.",
                    fontSize = 11.sp,
                    color = DarkMuted
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        titleError = it.isBlank()
                    },
                    label = { Text("Song Title*", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth().testTag("custom_title_input"),
                    singleLine = true,
                    isError = titleError,
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = EmeraldGlow,
                        unfocusedBorderColor = DarkMuted.copy(alpha = 0.5f)
                    )
                )

                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = { Text("Artist Name", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = EmeraldGlow,
                        unfocusedBorderColor = DarkMuted.copy(alpha = 0.5f)
                    )
                )

                OutlinedTextField(
                    value = album,
                    onValueChange = { album = it },
                    label = { Text("Album Name", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = EmeraldGlow,
                        unfocusedBorderColor = DarkMuted.copy(alpha = 0.5f)
                    )
                )

                OutlinedTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        urlError = it.isBlank()
                    },
                    label = { Text("Direct MP3 Audio stream URL*", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth().testTag("custom_url_input"),
                    singleLine = true,
                    isError = urlError,
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = EmeraldGlow,
                        unfocusedBorderColor = DarkMuted.copy(alpha = 0.5f)
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Text("Cancel", color = DarkMuted)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (title.isBlank()) titleError = true
                            if (url.isBlank()) urlError = true

                            if (title.isNotBlank() && url.isNotBlank()) {
                                onAddTrack(title, artist, album, url)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGlow, contentColor = Color.Black),
                        modifier = Modifier.testTag("custom_add_submit")
                    ) {
                        Text("Save & Add", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
