package cz.mareksmid.glassy

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi

@Composable
@UnstableApi
fun LoadingComponent(
    modifier: Modifier = Modifier,
    videoSbsMode: Boolean = false,
    onPdfSelected: (Uri) -> Unit = {},
    onVideoSelected: (Uri) -> Unit = {},
    onCalibration: () -> Unit = {},
    onChangeAdjust: ((Float) -> Float) -> Unit = {},
    onChangeZoom: ((Float) -> Float) -> Unit = {},
    onScrollBy: (Float) -> Unit = {},
    onVideoStartStop: () -> Unit = {},
    onVideoSbsMode: (Boolean) -> Unit = {},
) {
    @Composable
    fun openFileLauncher(onFileSelected: (Uri) -> Unit) = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onFileSelected(uri)
        }
    }

    val openPdfLauncher = openFileLauncher(onPdfSelected)
    val openVideoLauncher = openFileLauncher(onVideoSelected)

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Button(onClick = { openPdfLauncher.launch(arrayOf("application/pdf")) }) {
            Text("Open PDF")
        }
        Button(onClick = { openVideoLauncher.launch(arrayOf("video/*")) }) {
            Text("Open video")
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(videoSbsMode, onCheckedChange = { onVideoSbsMode(it) })
            Text("Video SBS mode")
        }
        Button(onClick = { onCalibration() }) {
            Text("Calibration")
        }

        Row() {
            Button(onClick = { onChangeAdjust { a -> a * 0.99f } }) {
                Text("Adjust -")
            }
            Button(onClick = { onChangeAdjust { a -> a * 1.01f } }) {
                Text("Adjust +")
            }
        }

        Row() {
            Button(onClick = { onChangeZoom { z -> z * 0.99f } }) {
                Text("Zoom -")
            }
            Button(onClick = { onChangeZoom { _ -> 1.0f } }) {
                Text("Zoom reset")
            }
            Button(onClick = { onChangeZoom { z -> z * 1.01f } }) {
                Text("Zoom +")
            }
        }
        Button(onClick = onVideoStartStop) {
            Text("Video start/stop")
        }

        Column(modifier = Modifier
            .background(Color.Green)
            .width(200.dp).height(400.dp)
            .scrollable(
                rememberScrollableState({delta -> onScrollBy(delta); delta}),
                Orientation.Vertical
            )
        ) { }

    }
}
