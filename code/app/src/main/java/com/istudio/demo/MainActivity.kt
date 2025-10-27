package com.istudio.demo

import android.content.ComponentName
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import android.os.Bundle as AndroidBundle

private const val SAMPLE_MP3 =
    "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3"
private const val SAMPLE_MP4 =
    "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { App() }
    }
}

@Composable
fun App() {
    MaterialTheme {
        Surface(Modifier.fillMaxSize()) {
            ControllerScreen()
        }
    }
}

@Composable
fun ControllerScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()

    var controller by remember { mutableStateOf<MediaController?>(null) }
    var currentKind by remember { mutableStateOf("audio") }
    var currentAudioUrl by remember { mutableStateOf(SAMPLE_MP3) }
    var currentVideoUrl by remember { mutableStateOf(SAMPLE_MP4) }

    LaunchedEffect(Unit) {
        val token = SessionToken(context, ComponentName(context, DualMediaService::class.java))
        controller = MediaController.Builder(context, token).buildAsync().await()
    }

    // Release controller when this composable leaves composition
    DisposableEffect(Unit) {
        onDispose { controller?.release() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Button(onClick = {
            currentKind = "audio"
            controller?.let { c ->
                scope.launch {
                    c.setMediaItem(audioItem(currentAudioUrl))
                    c.prepare()
                    c.play()
                }
            }
        }) { Text("Play Audio") }

        Spacer(Modifier.height(8.dp))

        Button(onClick = {
            currentKind = "video"
            controller?.let { c ->
                scope.launch {
                    c.setMediaItem(videoItem(currentVideoUrl))
                    c.prepare()
                    c.play()
                }
            }
        }) { Text("Play Video") }

        Spacer(Modifier.height(16.dp))

        Button(onClick = {
            if (currentKind == "audio") {
                currentKind = "video"
                controller?.let { c ->
                    scope.launch {
                        c.setMediaItem(videoItem(currentVideoUrl))
                        c.prepare(); c.play()
                    }
                }
            } else {
                currentKind = "audio"
                controller?.let { c ->
                    scope.launch {
                        c.setMediaItem(audioItem(currentAudioUrl))
                        c.prepare(); c.play()
                    }
                }
            }
        }) { Text("Toggle Audio ↔ Video") }

        Spacer(Modifier.height(16.dp))

        Button(onClick = {
            // Switch the source for the CURRENT kind (cache-bust by appending a timestamp)
            if (currentKind == "audio") {
                currentAudioUrl = "$SAMPLE_MP3?ts=${System.currentTimeMillis()}"
                controller?.let { c ->
                    scope.launch {
                        c.setMediaItem(audioItem(currentAudioUrl))
                        c.prepare(); c.play()
                    }
                }
            } else {
                currentVideoUrl = "$SAMPLE_MP4?ts=${System.currentTimeMillis()}"
                controller?.let { c ->
                    scope.launch {
                        c.setMediaItem(videoItem(currentVideoUrl))
                        c.prepare(); c.play()
                    }
                }
            }
        }) { Text("Switch Source (current kind)") }
    }
}

private fun audioItem(url: String): MediaItem {
    val meta = MediaMetadata.Builder()
        .setTitle("Sample MP3")
        .setArtist("Media3")
        .setExtras(AndroidBundle().apply { putString(DualMediaService.EXTRA_KIND, "audio") })
        .build()
    return MediaItem.Builder().setUri(url).setMediaMetadata(meta).build()
}

private fun videoItem(url: String): MediaItem {
    val meta = MediaMetadata.Builder()
        .setTitle("Sample MP4")
        .setArtist("Media3")
        .setExtras(AndroidBundle().apply { putString(DualMediaService.EXTRA_KIND, "video") })
        .build()
    return MediaItem.Builder().setUri(url).setMediaMetadata(meta).build()
}
