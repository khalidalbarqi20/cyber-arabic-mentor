package com.cyberarabic.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun LearningImagePreview(uriString: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var bitmap by remember(uriString) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(uriString) { mutableStateOf(false) }
    var loading by remember(uriString) { mutableStateOf(true) }

    DisposableEffect(bitmap) {
        onDispose {
            bitmap?.let { if (!it.isRecycled) it.recycle() }
        }
    }

    LaunchedEffect(uriString) {
        loading = true
        val decoded = withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(uriString)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                require(bounds.outWidth > 0 && bounds.outHeight > 0) { "الصورة غير متاحة" }
                require(bounds.outWidth <= 12000 && bounds.outHeight <= 12000) { "أبعاد الصورة تتجاوز الحد المدعوم" }
                var sample = 1
                while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
                val options = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                    ?: error("تعذر قراءة الصورة")
            }
        }
        decoded.onSuccess { bitmap = it }.onFailure { failed = true }
        loading = false
    }

    Box(modifier.fillMaxWidth().height(210.dp), contentAlignment = Alignment.Center) {
        when {
            loading -> CircularProgressIndicator()
            bitmap != null -> Image(bitmap!!.asImageBitmap(), contentDescription = "معاينة الصورة", modifier = Modifier.fillMaxWidth().height(210.dp), contentScale = ContentScale.Fit)
            failed -> Text("تعذرت معاينة الصورة؛ قد يكون الملف نُقل أو حُذف", color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
internal fun LearningVideoPreview(uriString: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var error by remember(uriString) { mutableStateOf(false) }
    AndroidView(
        modifier = modifier.fillMaxWidth().height(220.dp),
        factory = { viewContext ->
            VideoView(viewContext).apply {
                val controller = MediaController(viewContext)
                controller.setAnchorView(this)
                setMediaController(controller)
                setVideoURI(Uri.parse(uriString))
                setOnPreparedListener { player: MediaPlayer ->
                    player.isLooping = false
                }
                setOnErrorListener { _, _, _ ->
                    error = true
                    true
                }
            }
        },
        update = { view ->
            if (view.tag != uriString) {
                view.tag = uriString
                view.setVideoURI(Uri.parse(uriString))
            }
        },
        onRelease = { view -> runCatching { view.stopPlayback() } }
    )
    if (error) Text("تعذر تشغيل الفيديو؛ قد يكون الملف غير متاح أو ترميزه غير مدعوم.", color = MaterialTheme.colorScheme.error)
}
