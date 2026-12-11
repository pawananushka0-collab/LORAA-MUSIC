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

class MainActivity : ComponentActivity() {
    private var player: ExoPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        player = ExoPlayer.Builder(this).build()

        setContent {
            LoraaTheme {
                LoraaApp(
                    loadSongs = { loadDeviceSongs() },
                    player = player!!
                )
            }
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
            collection, projection, selection, null,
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
private fun LoraaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFFB7A0FF),
            secondary = Color(0xFF78D9F5),
            background = Color(0xFF080912),
            surface = Color(0xFF171827)
        ),
        content = content
    )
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
    var permissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
                else Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permission = if (Build.VERSION.SDK_INT >= 33)
        Manifest.permission.READ_MEDIA_AUDIO
    else Manifest.permission.READ_EXTERNAL_STORAGE

    val permissionLauncher = rememberLauncherForActivityResult(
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
        onDispose { player.removeListener(listener) }
    }

    var currentTab by remember { mutableStateOf("Home") }

    Scaffold(
        containerColor = Color(0xFF080912),
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xDD151626),
                contentColor = Color.White
            ) {
                listOf(
                    "Home" to Icons.Default.Home,
                    "Explore" to Icons.Default.Explore,
                    "Library" to Icons.Default.LibraryMusic
                ).forEach { (label, icon) ->
                    NavigationBarItem(
                        selected = currentTab == label,
                        onClick = { currentTab = label },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFFBDA9FF),
                            selectedTextColor = Color(0xFFBDA9FF),
                            indicatorColor = Color(0xFF34304D),
                            unselectedIconColor = Color.LightGray,
                            unselectedTextColor = Color.LightGray
                        )
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF17152C), Color(0xFF090A13), Color(0xFF080912))
                    )
                )
                .padding(padding)
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(22.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("LORAA", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                    Text("M U S I C", color = Color(0xFFBBA8FF), fontSize = 10.sp, letterSpacing = 5.sp)
                }
                IconButton(onClick = { if (permissionGranted) songs = loadSongs() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                }
            }
            Spacer(Modifier.height(24.dp))

            when (currentTab) {
                "Home" -> {
                    Text("YOUR SOUND. YOUR WORLD.", color = Color(0xFFBDA9FF), fontSize = 11.sp, letterSpacing = 2.sp)
                    Spacer(Modifier.height(12.dp))
                    GlassPanel {
                        Text("Welcome to LORAA", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text("Your music, beautifully brought together.", color = Color.LightGray, fontSize = 13.sp)
                        Spacer(Modifier.height(18.dp))
                        Button(
                            onClick = { currentTab = "Library" },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7659D9))
                        ) {
                            Icon(Icons.Default.LibraryMusic, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Open My Music")
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    Text("Made for your ears", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Text("Play music stored on your phone, then build your personal library.", color = Color.LightGray, fontSize = 13.sp)
                }
                "Explore" -> {
                    Text("EXPLORE", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    GlassPanel {
                        Text("Online music is coming next", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text("We will connect licensed music providers in the next development phase. No fake tracks or broken links.", color = Color.LightGray, fontSize = 13.sp)
                    }
                }
                else -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("MY LIBRARY", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("${songs.size} songs", color = Color(0xFFBDA9FF), fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(12.dp))
                    if (!permissionGranted) {
                        GlassPanel {
                            Text("Allow music access", color = Color.White, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Text("LORAA needs permission to find audio files on your device.", color = Color.LightGray, fontSize = 13.sp)
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = { permissionLauncher.launch(permission) }) {
                                Text("Grant permission")
                            }
                        }
                    } else if (songs.isEmpty()) {
                        GlassPanel {
                            Text("No local music found", color = Color.White, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Text("Add audio files to your phone, then tap refresh.", color = Color.LightGray, fontSize = 13.sp)
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 110.dp)
                        ) {
                            items(songs, key = { it.id }) { song ->
                                SongRow(song = song, selected = selectedSong?.id == song.id) {
                                    selectedSong = song
                                    player.setMediaItem(MediaItem.fromUri(song.uri))
                                    player.prepare()
                                    player.play()
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            selectedSong?.let { song ->
                GlassPanel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(42.dp).clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(listOf(Color(0xFF7659D9), Color(0xFF31AFCB)))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color.White)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(song.title, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(song.artist, color = Color.LightGray, fontSize = 11.sp, maxLines = 1)
                        }
                        IconButton(onClick = {
                            if (player.isPlaying) player.pause() else player.play()
                        }) {
                            Icon(
                                if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play or pause",
                                tint = Color.White
                            )
                        }
                        IconButton(onClick = { player.seekToNextMediaItem() }) {
                            Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = Color.White)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun GlassPanel(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xAA25243A))
            .padding(18.dp),
        content = content
    )
}

@Composable
private fun SongRow(song: Song, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) Color(0x663F356B) else Color(0x55202031))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF7054C9), Color(0xFF287E9D)))),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color.White)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(song.title, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(song.artist, color = Color.LightGray, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Default.PlayCircle, contentDescription = "Play", tint = Color(0xFFBDA9FF))
    }
}
