package cz.mareksmid.glassy

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun LoadingComponent(
    main: MainActivity,
    modifier: Modifier = Modifier,
    onFileSelected: (Uri) -> Unit = {},
    onCalibration: () -> Unit = {},
) {
    var selectedFile by remember { mutableStateOf<Uri?>(null) }

    val openFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedFile = uri
            onFileSelected(uri)
        }
    }

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Button(onClick = { openFileLauncher.launch(arrayOf("application/pdf")) }) {
            Text("Open file")
        }
        Button(onClick = { onCalibration() }) {
            Text("Calibration")
        }

        Button(onClick = {main.changeOffsetBy(-5)}) {
            Text("Offset -")
        }
        Button(onClick = {main.changeOffsetBy(+5)}) {
            Text("Offset +")
        }

        selectedFile?.let { uri ->
            Text(uri.toString())
        }
    }
}
