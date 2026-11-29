package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight vector icons for M2070 Control so we don't bundle the 44MB material-icons-extended DEX.
 */
object M2070Icons {

    private fun singlePathIcon(name: String, pathData: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(pathData).build()
    }

    val Print: ImageVector = singlePathIcon("Print") {
        path(fill = SolidColor(Color.White)) {
            moveTo(19f, 8f)
            horizontalLineTo(5f)
            curveTo(3.34f, 8f, 2f, 9.34f, 2f, 11f)
            verticalLineTo(17f)
            horizontalLineTo(6f)
            verticalLineTo(21f)
            horizontalLineTo(18f)
            verticalLineTo(17f)
            horizontalLineTo(22f)
            verticalLineTo(11f)
            curveTo(22f, 9.34f, 20.66f, 8f, 19f, 8f)
            close()
            moveTo(16f, 19f)
            horizontalLineTo(8f)
            verticalLineTo(14f)
            horizontalLineTo(16f)
            verticalLineTo(19f)
            close()
            moveTo(19f, 12f)
            curveTo(18.45f, 12f, 18f, 11.55f, 18f, 11f)
            curveTo(18f, 10.45f, 18.45f, 10f, 19f, 10f)
            curveTo(19.55f, 10f, 20f, 10.45f, 20f, 11f)
            curveTo(20f, 11.55f, 19.55f, 12f, 19f, 12f)
            close()
            moveTo(18f, 3f)
            horizontalLineTo(6f)
            verticalLineTo(7f)
            horizontalLineTo(18f)
            verticalLineTo(3f)
            close()
        }
    }

    val Scanner: ImageVector = singlePathIcon("Scanner") {
        path(fill = SolidColor(Color.White)) {
            moveTo(19.8f, 10.7f)
            lineTo(4.2f, 5f)
            lineTo(3.5f, 6.9f)
            lineTo(17.6f, 12f)
            horizontalLineTo(5f)
            curveTo(3.9f, 12f, 3f, 12.9f, 3f, 14f)
            verticalLineTo(18f)
            curveTo(3f, 19.1f, 3.9f, 20f, 5f, 20f)
            horizontalLineTo(19f)
            curveTo(20.1f, 20f, 21f, 19.1f, 21f, 18f)
            verticalLineTo(12.5f)
            curveTo(21f, 11.7f, 20.5f, 10.9f, 19.8f, 10.7f)
            close()
            moveTo(7f, 17f)
            horizontalLineTo(5f)
            verticalLineTo(15f)
            horizontalLineTo(7f)
            verticalLineTo(17f)
            close()
            moveTo(19f, 17f)
            horizontalLineTo(10f)
            verticalLineTo(15f)
            horizontalLineTo(19f)
            verticalLineTo(17f)
            close()
        }
    }

    val Dashboard: ImageVector = singlePathIcon("Dashboard") {
        path(fill = SolidColor(Color.White)) {
            moveTo(3f, 13f)
            horizontalLineTo(11f)
            verticalLineTo(3f)
            horizontalLineTo(3f)
            verticalLineTo(13f)
            close()
            moveTo(3f, 21f)
            horizontalLineTo(11f)
            verticalLineTo(15f)
            horizontalLineTo(3f)
            verticalLineTo(21f)
            close()
            moveTo(13f, 21f)
            horizontalLineTo(21f)
            verticalLineTo(11f)
            horizontalLineTo(13f)
            verticalLineTo(21f)
            close()
            moveTo(13f, 3f)
            verticalLineTo(9f)
            horizontalLineTo(21f)
            verticalLineTo(3f)
            horizontalLineTo(13f)
            close()
        }
    }

    val Memory: ImageVector = singlePathIcon("Memory") {
        path(fill = SolidColor(Color.White)) {
            moveTo(15f, 9f)
            horizontalLineTo(9f)
            verticalLineTo(15f)
            horizontalLineTo(15f)
            verticalLineTo(9f)
            close()
            moveTo(13f, 13f)
            horizontalLineTo(11f)
            verticalLineTo(11f)
            horizontalLineTo(13f)
            verticalLineTo(13f)
            close()
            moveTo(21f, 11f)
            verticalLineTo(9f)
            horizontalLineTo(19f)
            verticalLineTo(7f)
            curveTo(19f, 5.9f, 18.1f, 5f, 17f, 5f)
            horizontalLineTo(15f)
            verticalLineTo(3f)
            horizontalLineTo(13f)
            verticalLineTo(5f)
            horizontalLineTo(11f)
            verticalLineTo(3f)
            horizontalLineTo(9f)
            verticalLineTo(5f)
            horizontalLineTo(7f)
            curveTo(5.9f, 5f, 5f, 5.9f, 5f, 7f)
            verticalLineTo(9f)
            horizontalLineTo(3f)
            verticalLineTo(11f)
            horizontalLineTo(5f)
            verticalLineTo(13f)
            horizontalLineTo(3f)
            verticalLineTo(15f)
            horizontalLineTo(5f)
            verticalLineTo(17f)
            curveTo(5f, 18.1f, 5.9f, 19f, 7f, 19f)
            horizontalLineTo(9f)
            verticalLineTo(21f)
            horizontalLineTo(11f)
            verticalLineTo(19f)
            horizontalLineTo(13f)
            verticalLineTo(21f)
            horizontalLineTo(15f)
            verticalLineTo(19f)
            horizontalLineTo(17f)
            curveTo(18.1f, 19f, 19f, 18.1f, 19f, 17f)
            verticalLineTo(15f)
            horizontalLineTo(21f)
            verticalLineTo(13f)
            horizontalLineTo(19f)
            verticalLineTo(11f)
            horizontalLineTo(21f)
            close()
            moveTo(17f, 17f)
            horizontalLineTo(7f)
            verticalLineTo(7f)
            horizontalLineTo(17f)
            verticalLineTo(17f)
            close()
        }
    }

    val Usb: ImageVector = singlePathIcon("Usb") {
        path(fill = SolidColor(Color.White)) {
            moveTo(15f, 7f)
            verticalLineTo(11f)
            horizontalLineTo(16f)
            verticalLineTo(13f)
            horizontalLineTo(13f)
            verticalLineTo(5f)
            horizontalLineTo(15f)
            lineTo(12f, 1f)
            lineTo(9f, 5f)
            horizontalLineTo(11f)
            verticalLineTo(13f)
            horizontalLineTo(8f)
            verticalLineTo(10.93f)
            curveTo(8.7f, 10.56f, 9.2f, 9.85f, 9.2f, 9f)
            curveTo(9.2f, 7.78f, 8.22f, 6.8f, 7f, 6.8f)
            curveTo(5.78f, 6.8f, 4.8f, 7.78f, 4.8f, 9f)
            curveTo(4.8f, 9.85f, 5.3f, 10.56f, 6f, 10.93f)
            verticalLineTo(13f)
            curveTo(6f, 14.1f, 6.9f, 15f, 8f, 15f)
            horizontalLineTo(11f)
            verticalLineTo(18.05f)
            curveTo(10.29f, 18.42f, 9.8f, 19.15f, 9.8f, 20f)
            curveTo(9.8f, 21.22f, 10.78f, 22.2f, 12f, 22.2f)
            curveTo(13.22f, 22.2f, 14.2f, 21.22f, 14.2f, 20f)
            curveTo(14.2f, 19.15f, 13.71f, 18.42f, 13f, 18.05f)
            verticalLineTo(15f)
            horizontalLineTo(16f)
            curveTo(17.1f, 15f, 18f, 14.1f, 18f, 13f)
            verticalLineTo(11f)
            horizontalLineTo(19f)
            verticalLineTo(7f)
            horizontalLineTo(15f)
            close()
        }
    }

    val Eco: ImageVector = singlePathIcon("Eco") {
        path(fill = SolidColor(Color.White)) {
            moveTo(6.05f, 8.05f)
            curveTo(3.32f, 10.78f, 3.32f, 15.22f, 6.05f, 17.95f)
            curveTo(7.42f, 19.32f, 9.21f, 20f, 11f, 20f)
            curveTo(14.87f, 20f, 19f, 16.5f, 20f, 4f)
            curveTo(7.5f, 5f, 4f, 9.13f, 6.05f, 8.05f)
            close()
        }
    }

    val ContentCopy: ImageVector = singlePathIcon("ContentCopy") {
        path(fill = SolidColor(Color.White)) {
            moveTo(16f, 1f)
            horizontalLineTo(4f)
            curveTo(2.9f, 1f, 2f, 1.9f, 2f, 3f)
            verticalLineTo(17f)
            horizontalLineTo(4f)
            verticalLineTo(3f)
            horizontalLineTo(16f)
            verticalLineTo(1f)
            close()
            moveTo(19f, 5f)
            horizontalLineTo(8f)
            curveTo(6.9f, 5f, 6f, 5.9f, 6f, 7f)
            verticalLineTo(21f)
            curveTo(6f, 22.1f, 6.9f, 23f, 8f, 23f)
            horizontalLineTo(19f)
            curveTo(20.1f, 23f, 21f, 22.1f, 21f, 21f)
            verticalLineTo(7f)
            curveTo(21f, 5.9f, 20.1f, 5f, 19f, 5f)
            close()
            moveTo(19f, 21f)
            horizontalLineTo(8f)
            verticalLineTo(7f)
            horizontalLineTo(19f)
            verticalLineTo(21f)
            close()
        }
    }

    val Description: ImageVector = singlePathIcon("Description") {
        path(fill = SolidColor(Color.White)) {
            moveTo(14f, 2f)
            horizontalLineTo(6f)
            curveTo(4.9f, 2f, 4f, 2.9f, 4f, 4f)
            verticalLineTo(20f)
            curveTo(4f, 21.1f, 4.89f, 22f, 5.99f, 22f)
            horizontalLineTo(18f)
            curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f)
            verticalLineTo(8f)
            lineTo(14f, 2f)
            close()
            moveTo(16f, 18f)
            horizontalLineTo(8f)
            verticalLineTo(16f)
            horizontalLineTo(16f)
            verticalLineTo(18f)
            close()
            moveTo(16f, 14f)
            horizontalLineTo(8f)
            verticalLineTo(12f)
            horizontalLineTo(16f)
            verticalLineTo(14f)
            close()
            moveTo(13f, 9f)
            verticalLineTo(3.5f)
            lineTo(18.5f, 9f)
            horizontalLineTo(13f)
            close()
        }
    }

    val FolderOpen: ImageVector = singlePathIcon("FolderOpen") {
        path(fill = SolidColor(Color.White)) {
            moveTo(20f, 6f)
            horizontalLineTo(12f)
            lineTo(10f, 4f)
            horizontalLineTo(4f)
            curveTo(2.9f, 4f, 2f, 4.9f, 2f, 6f)
            verticalLineTo(18f)
            curveTo(2f, 19.1f, 2.9f, 20f, 4f, 20f)
            horizontalLineTo(20f)
            curveTo(21.1f, 20f, 22f, 19.1f, 22f, 18f)
            verticalLineTo(8f)
            curveTo(22f, 6.9f, 21.1f, 6f, 20f, 6f)
            close()
            moveTo(20f, 18f)
            horizontalLineTo(4f)
            verticalLineTo(8f)
            horizontalLineTo(20f)
            verticalLineTo(18f)
            close()
        }
    }

    val Image: ImageVector = singlePathIcon("Image") {
        path(fill = SolidColor(Color.White)) {
            moveTo(21f, 19f)
            verticalLineTo(5f)
            curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f)
            horizontalLineTo(5f)
            curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f)
            verticalLineTo(19f)
            curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f)
            horizontalLineTo(19f)
            curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
            close()
            moveTo(8.5f, 13.5f)
            lineTo(11f, 16.51f)
            lineTo(14.5f, 12f)
            lineTo(19f, 18f)
            horizontalLineTo(5f)
            lineTo(8.5f, 13.5f)
            close()
        }
    }

    val CameraAlt: ImageVector = singlePathIcon("CameraAlt") {
        path(fill = SolidColor(Color.White)) {
            moveTo(9f, 2f)
            lineTo(7.17f, 4f)
            horizontalLineTo(4f)
            curveTo(2.9f, 4f, 2f, 4.9f, 2f, 6f)
            verticalLineTo(18f)
            curveTo(2f, 19.1f, 2.9f, 20f, 4f, 20f)
            horizontalLineTo(20f)
            curveTo(21.1f, 20f, 22f, 19.1f, 22f, 18f)
            verticalLineTo(6f)
            curveTo(22f, 4.9f, 21.1f, 4f, 20f, 4f)
            horizontalLineTo(16.83f)
            lineTo(15f, 2f)
            horizontalLineTo(9f)
            close()
            moveTo(12f, 17f)
            curveTo(9.24f, 17f, 7f, 14.76f, 7f, 12f)
            curveTo(7f, 9.24f, 9.24f, 7f, 12f, 7f)
            curveTo(14.76f, 7f, 17f, 9.24f, 17f, 12f)
            curveTo(17f, 14.76f, 14.76f, 17f, 12f, 17f)
            close()
        }
    }

    val Download: ImageVector = singlePathIcon("Download") {
        path(fill = SolidColor(Color.White)) {
            moveTo(19f, 9f)
            horizontalLineTo(15f)
            verticalLineTo(3f)
            horizontalLineTo(9f)
            verticalLineTo(9f)
            horizontalLineTo(5f)
            lineTo(12f, 16f)
            lineTo(19f, 9f)
            close()
            moveTo(5f, 18f)
            verticalLineTo(20f)
            horizontalLineTo(19f)
            verticalLineTo(18f)
            horizontalLineTo(5f)
            close()
        }
    }

    val CropFree: ImageVector = singlePathIcon("CropFree") {
        path(fill = SolidColor(Color.White)) {
            moveTo(3f, 5f)
            verticalLineTo(9f)
            horizontalLineTo(5f)
            verticalLineTo(5f)
            horizontalLineTo(9f)
            verticalLineTo(3f)
            horizontalLineTo(5f)
            curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f)
            close()
            moveTo(5f, 15f)
            horizontalLineTo(3f)
            verticalLineTo(19f)
            curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f)
            horizontalLineTo(9f)
            verticalLineTo(19f)
            horizontalLineTo(5f)
            verticalLineTo(15f)
            close()
            moveTo(19f, 19f)
            horizontalLineTo(15f)
            verticalLineTo(21f)
            horizontalLineTo(19f)
            curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
            verticalLineTo(15f)
            horizontalLineTo(19f)
            verticalLineTo(19f)
            close()
            moveTo(19f, 3f)
            horizontalLineTo(15f)
            verticalLineTo(5f)
            horizontalLineTo(19f)
            verticalLineTo(9f)
            horizontalLineTo(21f)
            verticalLineTo(5f)
            curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f)
            close()
        }
    }

    val Tune: ImageVector = singlePathIcon("Tune") {
        path(fill = SolidColor(Color.White)) {
            moveTo(3f, 17f)
            verticalLineTo(19f)
            horizontalLineTo(9f)
            verticalLineTo(17f)
            horizontalLineTo(3f)
            close()
            moveTo(3f, 5f)
            verticalLineTo(7f)
            horizontalLineTo(13f)
            verticalLineTo(5f)
            horizontalLineTo(3f)
            close()
            moveTo(13f, 21f)
            verticalLineTo(19f)
            horizontalLineTo(21f)
            verticalLineTo(17f)
            horizontalLineTo(13f)
            verticalLineTo(15f)
            horizontalLineTo(11f)
            verticalLineTo(21f)
            horizontalLineTo(13f)
            close()
            moveTo(7f, 9f)
            verticalLineTo(11f)
            horizontalLineTo(3f)
            verticalLineTo(13f)
            horizontalLineTo(7f)
            verticalLineTo(15f)
            horizontalLineTo(9f)
            verticalLineTo(9f)
            horizontalLineTo(7f)
            close()
            moveTo(21f, 13f)
            verticalLineTo(11f)
            horizontalLineTo(11f)
            verticalLineTo(13f)
            horizontalLineTo(21f)
            close()
            moveTo(15f, 9f)
            horizontalLineTo(17f)
            verticalLineTo(7f)
            horizontalLineTo(21f)
            verticalLineTo(5f)
            horizontalLineTo(17f)
            verticalLineTo(3f)
            horizontalLineTo(15f)
            verticalLineTo(9f)
            close()
        }
    }

    val Remove: ImageVector = singlePathIcon("Remove") {
        path(fill = SolidColor(Color.White)) {
            moveTo(19f, 13f)
            horizontalLineTo(5f)
            verticalLineTo(11f)
            horizontalLineTo(19f)
            verticalLineTo(13f)
            close()
        }
    }

    val RestartAlt: ImageVector = singlePathIcon("RestartAlt") {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 5f)
            verticalLineTo(2f)
            lineTo(8f, 6f)
            lineTo(12f, 10f)
            verticalLineTo(7f)
            curveTo(15.31f, 7f, 18f, 9.69f, 18f, 13f)
            curveTo(18f, 15.97f, 15.84f, 18.43f, 13f, 18.91f)
            verticalLineTo(20.93f)
            curveTo(16.95f, 20.44f, 20f, 17.08f, 20f, 13f)
            curveTo(20f, 8.58f, 16.42f, 5f, 12f, 5f)
            close()
            moveTo(6f, 13f)
            curveTo(6f, 11.35f, 6.67f, 9.85f, 7.76f, 8.76f)
            lineTo(6.34f, 7.34f)
            curveTo(4.9f, 8.79f, 4f, 10.79f, 4f, 13f)
            curveTo(4f, 17.08f, 7.05f, 20.44f, 11f, 20.93f)
            verticalLineTo(18.91f)
            curveTo(8.16f, 18.43f, 6f, 15.97f, 6f, 13f)
            close()
        }
    }

    val Layers: ImageVector = singlePathIcon("Layers") {
        path(fill = SolidColor(Color.White)) {
            moveTo(11.99f, 18.54f)
            lineTo(4.62f, 12.81f)
            lineTo(3f, 14.07f)
            lineTo(12f, 21.07f)
            lineTo(21f, 14.07f)
            lineTo(19.37f, 12.8f)
            lineTo(11.99f, 18.54f)
            close()
            moveTo(12f, 16f)
            lineTo(19.36f, 10.27f)
            lineTo(21f, 9f)
            lineTo(12f, 2f)
            lineTo(3f, 9f)
            lineTo(4.63f, 10.27f)
            lineTo(12f, 16f)
            close()
        }
    }
}
