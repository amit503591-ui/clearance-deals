package com.ldtp.deals.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight vector icons built directly with ImageVector so the release APK
 * does not depend on the 15MB material-icons-extended library.
 */
object AppIcons {

    val Bolt: ImageVector by lazy {
        icon("Bolt") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(11f, 21f)
                horizontalLineTo(10f)
                lineTo(11f, 14f)
                horizontalLineTo(7.5f)
                curveTo(6.92f, 14f, 6.68f, 13.32f, 7.04f, 12.88f)
                lineTo(13.5f, 3f)
                horizontalLineTo(14.5f)
                lineTo(13.5f, 10f)
                horizontalLineTo(17f)
                curveTo(17.58f, 10f, 17.82f, 10.68f, 17.46f, 11.12f)
                lineTo(11f, 21f)
                close()
            }
        }
    }

    val Flame: ImageVector by lazy {
        icon("Flame") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(13.5f, 0.67f)
                curveTo(13.5f, 0.67f, 14.24f, 3.32f, 14.24f, 5.47f)
                curveTo(14.24f, 7.53f, 12.89f, 9.2f, 10.83f, 9.2f)
                curveTo(8.76f, 9.2f, 7.2f, 7.53f, 7.2f, 5.47f)
                lineTo(7.23f, 5.11f)
                curveTo(5.21f, 7.51f, 4f, 10.62f, 4f, 14f)
                curveTo(4f, 18.42f, 7.58f, 22f, 12f, 22f)
                curveTo(16.42f, 22f, 20f, 18.42f, 20f, 14f)
                curveTo(20f, 8.61f, 17.41f, 3.8f, 13.5f, 0.67f)
                close()
            }
        }
    }

    val Grid: ImageVector by lazy {
        icon("Grid") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 3f); horizontalLineTo(11f); verticalLineTo(11f); horizontalLineTo(3f); close()
                moveTo(13f, 3f); horizontalLineTo(21f); verticalLineTo(11f); horizontalLineTo(13f); close()
                moveTo(3f, 13f); horizontalLineTo(11f); verticalLineTo(21f); horizontalLineTo(3f); close()
                moveTo(13f, 13f); horizontalLineTo(21f); verticalLineTo(21f); horizontalLineTo(13f); close()
            }
        }
    }

    val Tag: ImageVector by lazy {
        icon("Tag") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(21.41f, 11.58f)
                lineTo(12.41f, 2.58f)
                curveTo(12.05f, 2.22f, 11.55f, 2f, 11f, 2f)
                horizontalLineTo(4f)
                curveTo(2.9f, 2f, 2f, 2.9f, 2f, 4f)
                verticalLineTo(11f)
                curveTo(2f, 11.55f, 2.22f, 12.05f, 2.59f, 12.42f)
                lineTo(11.59f, 21.42f)
                curveTo(11.95f, 21.78f, 12.45f, 22f, 13f, 22f)
                curveTo(13.55f, 22f, 14.05f, 21.78f, 14.41f, 21.41f)
                lineTo(21.41f, 14.41f)
                curveTo(21.78f, 14.05f, 22f, 13.55f, 22f, 13f)
                curveTo(22f, 12.45f, 21.77f, 11.94f, 21.41f, 11.58f)
                close()
                moveTo(5.5f, 7f)
                curveTo(4.67f, 7f, 4f, 6.33f, 4f, 5.5f)
                curveTo(4f, 4.67f, 4.67f, 4f, 5.5f, 4f)
                curveTo(6.33f, 4f, 7f, 4.67f, 7f, 5.5f)
                curveTo(7f, 6.33f, 6.33f, 7f, 5.5f, 7f)
                close()
            }
        }
    }

    val Sun: ImageVector by lazy {
        icon("Sun") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 2f); verticalLineTo(4f)
                moveTo(12f, 20f); verticalLineTo(22f)
                moveTo(4.93f, 4.93f); lineTo(6.34f, 6.34f)
                moveTo(17.66f, 17.66f); lineTo(19.07f, 19.07f)
                moveTo(2f, 12f); horizontalLineTo(4f)
                moveTo(20f, 12f); horizontalLineTo(22f)
                moveTo(6.34f, 17.66f); lineTo(4.93f, 19.07f)
                moveTo(19.07f, 4.93f); lineTo(17.66f, 6.34f)
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 7f)
                arcTo(5f, 5f, 0f, true, true, 12f, 17f)
                arcTo(5f, 5f, 0f, true, true, 12f, 7f)
                close()
            }
        }
    }

    val Moon: ImageVector by lazy {
        icon("Moon") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 3f)
                curveTo(7.03f, 3f, 3f, 7.03f, 3f, 12f)
                curveTo(3f, 16.97f, 7.03f, 21f, 12f, 21f)
                curveTo(15.53f, 21f, 18.59f, 18.96f, 20.06f, 15.98f)
                curveTo(19.23f, 16.31f, 18.33f, 16.5f, 17.38f, 16.5f)
                curveTo(13.3f, 16.5f, 10f, 13.2f, 10f, 9.12f)
                curveTo(10f, 6.84f, 11.04f, 4.81f, 12.67f, 3.46f)
                curveTo(12.45f, 3.16f, 12.23f, 3f, 12f, 3f)
                close()
            }
        }
    }

    val Smartphone: ImageVector by lazy {
        icon("Smartphone") {
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(17f, 1.01f)
                lineTo(7f, 1f)
                curveTo(5.9f, 1f, 5f, 1.9f, 5f, 3f)
                verticalLineTo(21f)
                curveTo(5f, 22.1f, 5.9f, 23f, 7f, 23f)
                horizontalLineTo(17f)
                curveTo(18.1f, 23f, 19f, 22.1f, 19f, 21f)
                verticalLineTo(3f)
                curveTo(19f, 1.9f, 18.1f, 1.01f, 17f, 1.01f)
                close()
                moveTo(17f, 19f)
                horizontalLineTo(7f)
                verticalLineTo(5f)
                horizontalLineTo(17f)
                verticalLineTo(19f)
                close()
            }
        }
    }

    val Download: ImageVector by lazy {
        icon("Download") {
            path(fill = SolidColor(Color.Black)) {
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
    }

    val WifiOff: ImageVector by lazy {
        icon("WifiOff") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 2f); lineTo(22f, 22f)
                moveTo(8.5f, 16.5f); quadTo(12f, 13.5f, 15.5f, 16.5f)
                moveTo(5f, 12.5f); quadTo(8f, 10f, 11f, 10.2f)
                moveTo(16f, 11f); quadTo(18f, 11.7f, 19.5f, 13f)
                moveTo(2f, 8.8f); quadTo(5f, 6.5f, 8.5f, 6f)
                moveTo(13f, 5.8f); quadTo(18f, 6f, 22f, 8.8f)
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 18.5f)
                arcTo(1.5f, 1.5f, 0f, true, true, 12f, 21.5f)
                arcTo(1.5f, 1.5f, 0f, true, true, 12f, 18.5f)
                close()
            }
        }
    }

    val ShieldCheck: ImageVector by lazy {
        icon("ShieldCheck") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f)
                lineTo(4f, 5f)
                verticalLineTo(11f)
                curveTo(4f, 16.55f, 7.84f, 21.74f, 12f, 23f)
                curveTo(16.16f, 21.74f, 20f, 16.55f, 20f, 11f)
                verticalLineTo(5f)
                lineTo(12f, 2f)
                close()
            }
        }
    }

    val Storage: ImageVector by lazy {
        icon("Storage") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(2f, 20f); horizontalLineTo(22f); verticalLineTo(16f); horizontalLineTo(2f); close()
                moveTo(2f, 4f); verticalLineTo(8f); horizontalLineTo(22f); verticalLineTo(4f); close()
                moveTo(2f, 14f); horizontalLineTo(22f); verticalLineTo(10f); horizontalLineTo(2f); close()
            }
        }
    }

    private fun icon(
        name: String,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()
}
