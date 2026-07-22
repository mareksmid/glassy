package cz.mareksmid.glassy

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi

private val ScrollBackgroundColor = Color(0xFF3B85AE)
private val ScrollBorderColor = Color(0xFF0F212C)

@Composable
@UnstableApi
fun LoadingComponent(
    modifier: Modifier = Modifier,
    mode: Mode?,
    videoPlaying: Boolean,
    videoSbsMode: Boolean,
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
        SingleChoiceSegmentedButtonRow {
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                onClick = { openPdfLauncher.launch(arrayOf("application/pdf")) },
                selected = mode == Mode.PDF,
                label = { Text("PDF") },
            )
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                onClick = { openVideoLauncher.launch(arrayOf("video/*")) },
                selected = mode == Mode.VIDEO,
                label = { Text("video") },
            )
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                onClick = onCalibration,
                selected = mode == Mode.CALIBRATION,
                label = { Text("calibration") },
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.toggleable(
                value = videoSbsMode,
                onValueChange = { onVideoSbsMode(it) },
                role = Role.Checkbox,
            ),
        ) {
            Checkbox(videoSbsMode, onCheckedChange = null, enabled = mode == Mode.VIDEO)
            Text("Video SBS mode")
        }

        SingleChoiceSegmentedButtonRow {
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                onClick = { onChangeAdjust { a -> a * 0.99f } },
                selected = false,
                label = { Text("Adjust -") },
            )
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                onClick = { onChangeAdjust { a -> a * 1.01f } },
                selected = false,
                label = { Text("Adjust +") },
            )
        }

        SingleChoiceSegmentedButtonRow {
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                onClick = { onChangeZoom { z -> z * 0.99f } },
                selected = false,
                label = { Text("Zoom -") },
            )
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                onClick = { onChangeZoom { _ -> 1.0f } },
                selected = false,
                label = { Text("100%") },
            )
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                onClick = { onChangeZoom { z -> z * 1.01f } },
                selected = false,
                label = { Text("Zoom +") },
            )
        }
        Button(onClick = onVideoStartStop, enabled = mode == Mode.VIDEO) {
            Text(if (videoPlaying) "\u2016" else "\u25B6")
        }

        Column(modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(ScrollBackgroundColor)
            .width(150.dp).height(500.dp)
            .border(2.dp, ScrollBorderColor, RoundedCornerShape(16.dp))
            .scrollable(
                rememberScrollableState({delta -> onScrollBy(delta); delta}),
                Orientation.Vertical
            )
        ) { }

    }
}
