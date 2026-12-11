package com.loraa.music

import android.Manifest
import android.content.ContentUris
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val uri: Uri
)

private val Background = Color(0xFF080812)
private val Purple = Color(0xFFAC8CFF)
private val Blue = Color(0xFF65DDF5)
private val Muted = Color(0xFFAAA8BC)
private val Panel = Color(0xFF171626)

class MainActivity : ComponentActivity() {

    private var player: ExoPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        player = ExoPlayer.Builder(this).build()

        setContent {
            LoraaApp(
                loadSongs = { loadDeviceSongs() },
                player = player!!
            )
        }
    }

    private fun loadDeviceSongs(): List<Song> {
        val songs = mutableListOf<Song>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST
        )

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"

        contentResolver.query(
            collection,
            projection,
            selection,
            null,
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
        )?.use { cursor ->

            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val title = cursor.getString(titleCol) ?: "Unknown title"
                val artist = cursor.getString(artistCol) ?: "Unknown artist"

                songs.add(
                    Song(
                        id = id,
                        title = title,
                        artist = artist,
                        uri = ContentUris.withAppendedId(collection, id)
                    )
                )
            }
        }

        return songs
    }

    override fun onDestroy() {
        player?.release()
        player = null
        super.onDestroy()
    }
}

@Composable
private fun LoraaApp(
    loadSongs: () -> List<Song>,
    player: ExoPlayer
) {
    val context = androidx.compose.ui.platform.LocalContext.current

    var songs by remember { mutableStateOf(emptyList<Song>()) }
    var selectedSong by remember { mutableStateOf<Song?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var currentTab by remember { mutableStateOf("Home") }
    var searchQuery by remember { mutableStateOf("") }
    var favorites by remember { mutableStateOf(setOf<Long>()) }

    val permission = if (Build.VERSION.SDK_INT >= 33) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var permissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                permission
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            permissionGranted = granted
            if (granted) songs = loadSongs()
        }

    LaunchedEffect(permissionGranted) {
        if (permissionGranted) songs = loadSongs()
    }

    DisposableEffect(player) {
        val listener = object : androidx.media3.common.Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
        }

        player.addListener(listener)

        onDispose {
            player.removeListener(listener)
        }
    }

    val filteredSongs = songs.filter {
        it.title.contains(searchQuery, ignoreCase = true) ||
        it.artist.contains(searchQuery, ignoreCase = true)
    }

    val favoriteSongs = songs.filter { favorites.contains(it.id) }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Purple,
            secondary = Blue,
            background = Background,
            surface = Panel
        )
    ) {
        Scaffold(
            containerColor = Background,
            bottomBar = {
                Column {
                    selectedSong?.let { song ->
                        MiniPlayer(
                            song = song,
                            isPlaying = isPlaying,
                            onPlayPause = {
                                if (player.isPlaying) player.pause()
                                else player.play()
                            }
                        )
                    }

                    NavigationBar(
                        containerColor = Color(0xFF11111F),
                        contentColor = Color.White
                    ) {
                        val tabs = listOf(
                            Triple("Home", Icons.Default.Home, "Home"),
                            Triple("Explore", Icons.Default.Explore, "Explore"),
                            Triple("Library", Icons.Default.LibraryMusic, "Library")
                        )

                        tabs.forEach { (label, icon, _) ->
                            NavigationBarItem(
                                selected = currentTab == label,
                                onClick = { currentTab = label },
                                icon = {
                                    Icon(icon, contentDescription = label)
                                },
                                label = {
                                    Text(label, fontSize = 11.sp)
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Purple,
                                    selectedTextColor = Purple,
                                    indicatorColor = Color(0xFF30264B),
                                    unselectedIconColor = Muted,
                                    unselectedTextColor = Muted
                                )
                            )
                        }
                    }
                }
            }
        ) { padding ->

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF201735),
                                Color(0xFF10101D),
                                Background
                            )
                        )
                    )
                    .padding(padding),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 20.dp,
                    bottom = 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {

                item {
                    Header(
                        onRefresh = {
                            if (permissionGranted) songs = loadSongs()
                            else permissionLauncher.launch(permission)
                        }
                    )
                }

                when (currentTab) {

                    "Home" -> {
                        item {
                            Text(
                                "YOUR SOUND. YOUR WORLD.",
                                color = Purple,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 3.sp
                            )
                        }

                        item {
                            HeroCard(
                                songCount = songs.size,
                                onOpenLibrary = { currentTab = "Library" }
                            )
                        }

                        item {
                            SectionTitle(
                                "Made for your ears",
                                "YOUR MUSIC SPACE"
                            )
                        }

                        item {
                            FeatureCard(
                                icon = Icons.Default.LibraryMusic,
                                title = "Your personal library",
                                subtitle = "${songs.size} songs found on your device",
                                onClick = { currentTab = "Library" }
                            )
                        }

                        item {
                            SectionTitle("Your favorites", "COLLECTION")
                        }

                        if (favoriteSongs.isEmpty()) {
                            item {
                                EmptyCard(
                                    "Your favorites will appear here.",
                                    "Tap the heart on a song to save it."
                                )
                            }
                        } else {
                            items(favoriteSongs.take(5), key = { it.id }) { song ->
                                SongRow(
                                    song = song,
                                    selected = selectedSong?.id == song.id,
                                    favorite = true,
                                    onFavorite = {
                                        favorites = favorites - song.id
                                    },
                                    onClick = {
                                        selectedSong = song
                                        player.setMediaItem(MediaItem.fromUri(song.uri))
                                        player.prepare()
                                        player.play()
                                    }
                                )
                            }
                        }
                    }

                    "Explore" -> {
                        item {
                            Text(
                                "EXPLORE",
                                color = Color.White,
                                fontSize = 29.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        item {
                            Text(
                                "Discover your next sound.",
                                color = Muted,
                                fontSize = 14.sp
                            )
                        }

                        item {
                            ExploreCard()
                        }

                        item {
                            FeatureCard(
                                icon = Icons.Default.Headphones,
                                title = "Your sound, your way",
                                subtitle = "Online music services will be added through authorized music providers.",
                                onClick = {}
                            )
                        }
                    }

                    else -> {
                        item {
                            Text(
                                "YOUR LIBRARY",
                                color = Color.White,
                                fontSize = 27.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        item {
                            Text(
                                "${songs.size} TRACKS  •  ${favoriteSongs.size} FAVORITES",
                                color = Purple,
                                fontSize = 10.sp,
                                letterSpacing = 2.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        item {
                            SearchBox(
                                value = searchQuery,
                                onValueChange = { searchQuery = it }
                            )
                        }

                        if (!permissionGranted) {
                            item {
                                EmptyCard(
                                    "Music access needed",
                                    "Allow LORAA to find audio files stored on your phone."
                                )

                                Button(
                                    onClick = {
                                        permissionLauncher.launch(permission)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Purple
                                    )
                                ) {
                                    Text("Grant music permission", color = Background)
                                }
                            }
                        } else if (filteredSongs.isEmpty()) {
                            item {
                                EmptyCard(
                                    if (songs.isEmpty()) "No music found" else "No matching songs",
                                    if (songs.isEmpty())
                                        "Add audio files to your phone and refresh your library."
                                    else
                                        "Try another song title or artist."
                                )
                            }
                        } else {
                            items(filteredSongs, key = { it.id }) { song ->
                                SongRow(
                                    song = song,
                                    selected = selectedSong?.id == song.id,
                                    favorite = favorites.contains(song.id),
                                    onFavorite = {
                                        favorites =
                                            if (favorites.contains(song.id)) {
                                                favorites - song.id
                                            } else {
                                                favorites + song.id
                                            }
                                    },
                                    onClick = {
                                        selectedSong = song
                                        player.setMediaItem(MediaItem.fromUri(song.uri))
                                        player.prepare()
                                        player.play()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(onRefresh: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "LORAA",
                    color = Color.White,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 3.sp
                )
                Text(
                    " MUSIC",
                    color = Purple,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                "YOUR SOUND. YOUR WORLD.",
                color = Muted,
                fontSize = 9.sp,
                letterSpacing = 2.sp
            )
        }

        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color(0xFF29213E))
                .clickable { onRefresh() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Refresh,
                contentDescription = "Refresh music",
                tint = Purple
            )
        }
    }
}

@Composable
private fun HeroCard(
    songCount: Int,
    onOpenLibrary: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFF6949B9),
                        Color(0xFF30265C),
                        Color(0xFF142D48)
                    )
                )
            )
            .padding(22.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(Color(0x33FFFFFF))
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Text(
                "✦  PREMIUM MUSIC EXPERIENCE",
                color = Color.White,
                fontSize = 9.sp,
                letterSpacing = 1.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(24.dp))

        Text(
            "Feel every\nbeat.",
            color = Color.White,
            fontSize = 38.sp,
            lineHeight = 43.sp,
            fontWeight = FontWeight.Black
        )

        Spacer(Modifier.height(9.dp))

        Text(
            "Your music. Your moments. All in one place.",
            color = Color(0xFFDCD5F5),
            fontSize = 13.sp
        )

        Spacer(Modifier.height(23.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onOpenLibrary,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF32245D)
                ),
                shape = RoundedCornerShape(15.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(5.dp))
                Text("Open my music", fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.width(12.dp))

            Text(
                "$songCount tracks",
                color = Color.White,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun SectionTitle(
    title: String,
    subtitle: String
) {
    Column {
        Text(
            subtitle,
            color = Blue,
            fontSize = 9.sp,
            letterSpacing = 2.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            title,
            color = Color.White,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun FeatureCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Panel)
            .clickable { onClick() }
            .padding(17.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(49.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(Color(0xFF332653)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Purple)
        }

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                subtitle,
                color = Muted,
                fontSize = 11.sp
            )
        }

        Icon(
            Icons.Default.ChevronRight,
            contentDescription = null,
            tint = Muted
        )
    }
}

@Composable
private fun ExploreCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF253C60), Color(0xFF35214E))
                )
            )
            .padding(22.dp)
    ) {
        Icon(
            Icons.Default.Explore,
            contentDescription = null,
            tint = Blue,
            modifier = Modifier.size(34.dp)
        )

        Spacer(Modifier.height(15.dp))

        Text(
            "A world of music.",
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Black
        )

        Spacer(Modifier.height(8.dp))

        Text(
            "Online discovery is coming next. LORAA will connect to authorized music services.",
            color = Color(0xFFD2D5E7),
            fontSize = 13.sp,
            lineHeight = 20.sp
        )

        Spacer(Modifier.height(15.dp))

        Text(
            "COMING NEXT  •  ONLINE DISCOVERY",
            color = Blue,
            fontSize = 9.sp,
            letterSpacing = 1.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SearchBox(
    value: String,
    onValueChange: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(17.dp))
            .background(Color(0xFF1B1A2B))
            .padding(horizontal = 15.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Default.Search,
            contentDescription = "Search",
            tint = Purple
        )

        Spacer(Modifier.width(10.dp))

        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(
                color = Color.White,
                fontSize = 14.sp
            ),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(Purple),
            decorationBox = { innerTextField ->
                Box {
                    if (value.isEmpty()) {
                        Text(
                            "Search songs or artists...",
                            color = Muted,
                            fontSize = 14.sp
                        )
                    }
                    innerTextField()
                }
            },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun EmptyCard(
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Panel)
            .padding(20.dp)
    ) {
        Icon(
            Icons.Default.MusicNote,
            contentDescription = null,
            tint = Purple,
            modifier = Modifier.size(30.dp)
        )

        Spacer(Modifier.height(12.dp))

        Text(
            title,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )

        Spacer(Modifier.height(6.dp))

        Text(
            subtitle,
            color = Muted,
            fontSize = 12.sp,
            lineHeight = 18.sp
        )
    }
}

@Composable
private fun SongRow(
    song: Song,
    selected: Boolean,
    favorite: Boolean,
    onFavorite: () -> Unit,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(19.dp))
            .background(
                if (selected) Color(0xFF30264B)
                else Color(0xFF171626)
            )
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(49.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF7858D2),
                            Color(0xFF287F9E)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.MusicNote,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(25.dp)
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                song.title,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(4.dp))

            Text(
                song.artist,
                color = Muted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(onClick = onFavorite) {
            Icon(
                if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = "Favorite",
                tint = if (favorite) Color(0xFFFF76A8) else Muted
            )
        }

        Icon(
            if (selected) Icons.Default.Equalizer else Icons.Default.PlayArrow,
            contentDescription = "Play song",
            tint = Purple
        )
    }
}

@Composable
private fun MiniPlayer(
    song: Song,
    isPlaying: Boolean,
    onPlayPause: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF30244D), Color(0xFF172D42))
                )
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(39.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(Color(0xFF7659C8)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.MusicNote,
                contentDescription = null,
                tint = Color.White
            )
        }

        Spacer(Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                song.title,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                song.artist,
                color = Muted,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(onClick = onPlayPause) {
            Icon(
                if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = "Play or pause",
                tint = Color.White
            )
        }
    }
}
