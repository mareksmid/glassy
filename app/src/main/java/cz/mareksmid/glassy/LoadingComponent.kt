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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
@androidx.media3.common.util.UnstableApi
fun LoadingComponent(
    main: MainActivity,
    modifier: Modifier = Modifier,
    onPdfSelected: (Uri) -> Unit = {},
    onVideoSelected: (Uri) -> Unit = {},
    onCalibration: () -> Unit = {},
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
        Button(onClick = { onCalibration() }) {
            Text("Calibration")
        }

        Row() {
            Button(onClick = { main.changeAdjustBy(0.99f) }) {
                Text("Adjust -")
            }
            Button(onClick = { main.changeAdjustBy(1.01f) }) {
                Text("Adjust +")
            }
        }

        Column(modifier = Modifier
            .background(Color.Green)
            .width(200.dp).height(400.dp)
            .scrollable(
                rememberScrollableState({delta -> main.scrollPdfBy(delta); delta}),
                Orientation.Vertical
            )
        ) { }

    }
}
