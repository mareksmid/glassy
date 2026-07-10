package cz.mareksmid.glassy

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.pdf.PdfDocument
import androidx.pdf.compose.PdfViewer
import androidx.pdf.compose.PdfViewerState

@Composable
fun PdfComponent(pdfDocument: PdfDocument, modifier: Modifier = Modifier) {
    val pdfState = remember { PdfViewerState() }

    PdfViewer(
        pdfDocument = pdfDocument,
        state = pdfState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(0.dp),
        pagesPerRow = 1,
        isFormFillingEnabled = false,
        isImageSelectionEnabled = false,
    )
}
