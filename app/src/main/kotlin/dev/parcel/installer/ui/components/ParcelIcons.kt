package dev.parcel.installer.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.unit.dp

/**
 * Lightweight, zero-dependency rounded line icon set replacing the multi-megabyte
 * material-icons-extended artifact so Parcel stays compact and builds fast.
 */
object ParcelIcons {

    private fun stroked(
        name: String,
        build: PathBuilder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        addPath(
            pathData = PathBuilder().apply(build).nodes,
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
    }.build()

    val Add: ImageVector by lazy {
        stroked("Add") {
            moveTo(12f, 5f); lineTo(12f, 19f)
            moveTo(5f, 12f); lineTo(19f, 12f)
        }
    }

    val ArrowBack: ImageVector by lazy {
        stroked("ArrowBack") {
            moveTo(19f, 12f); lineTo(5f, 12f)
            moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f)
        }
    }

    val Check: ImageVector by lazy {
        stroked("Check") {
            moveTo(5f, 12.5f); lineTo(10f, 17.5f); lineTo(19f, 7f)
        }
    }

    val CheckCircle: ImageVector by lazy {
        stroked("CheckCircle") {
            moveTo(21f, 12f)
            arcTo(9f, 9f, 0f, false, true, 3f, 12f)
            arcTo(9f, 9f, 0f, false, true, 21f, 12f)
            moveTo(8.5f, 12.5f); lineTo(11f, 15f); lineTo(15.8f, 9.5f)
        }
    }

    val Close: ImageVector by lazy {
        stroked("Close") {
            moveTo(6f, 6f); lineTo(18f, 18f)
            moveTo(18f, 6f); lineTo(6f, 18f)
        }
    }

    val ChevronDown: ImageVector by lazy {
        stroked("ChevronDown") {
            moveTo(6f, 9.5f); lineTo(12f, 15.5f); lineTo(18f, 9.5f)
        }
    }

    val ChevronUp: ImageVector by lazy {
        stroked("ChevronUp") {
            moveTo(6f, 14.5f); lineTo(12f, 8.5f); lineTo(18f, 14.5f)
        }
    }

    val Download: ImageVector by lazy {
        stroked("Download") {
            moveTo(12f, 4f); lineTo(12f, 15f)
            moveTo(7.5f, 10.5f); lineTo(12f, 15f); lineTo(16.5f, 10.5f)
            moveTo(5f, 19f); lineTo(19f, 19f)
        }
    }

    val Upload: ImageVector by lazy {
        stroked("Upload") {
            moveTo(12f, 16f); lineTo(12f, 5f)
            moveTo(7.5f, 9.5f); lineTo(12f, 5f); lineTo(16.5f, 9.5f)
            moveTo(5f, 19f); lineTo(19f, 19f)
        }
    }

    val Package: ImageVector by lazy {
        stroked("Package") {
            moveTo(12f, 3f); lineTo(20f, 7.5f); lineTo(20f, 16.5f); lineTo(12f, 21f)
            lineTo(4f, 16.5f); lineTo(4f, 7.5f); close()
            moveTo(4f, 7.5f); lineTo(12f, 12f); lineTo(20f, 7.5f)
            moveTo(12f, 12f); lineTo(12f, 21f)
        }
    }

    val Layers: ImageVector by lazy {
        stroked("Layers") {
            moveTo(12f, 4f); lineTo(20f, 8.5f); lineTo(12f, 13f); lineTo(4f, 8.5f); close()
            moveTo(4f, 12.5f); lineTo(12f, 17f); lineTo(20f, 12.5f)
            moveTo(4f, 16.5f); lineTo(12f, 21f); lineTo(20f, 16.5f)
        }
    }

    val Folder: ImageVector by lazy {
        stroked("Folder") {
            moveTo(3.5f, 7.5f); lineTo(9.5f, 7.5f); lineTo(11.5f, 9.5f); lineTo(20.5f, 9.5f)
            lineTo(20.5f, 18.5f); lineTo(3.5f, 18.5f); close()
        }
    }

    val FileDoc: ImageVector by lazy {
        stroked("FileDoc") {
            moveTo(6.5f, 3.5f); lineTo(14f, 3.5f); lineTo(18.5f, 8f); lineTo(18.5f, 20.5f)
            lineTo(6.5f, 20.5f); close()
            moveTo(14f, 3.5f); lineTo(14f, 8f); lineTo(18.5f, 8f)
        }
    }

    val Search: ImageVector by lazy {
        stroked("Search") {
            moveTo(17.5f, 10.5f)
            arcTo(7f, 7f, 0f, false, true, 3.5f, 10.5f)
            arcTo(7f, 7f, 0f, false, true, 17.5f, 10.5f)
            moveTo(15.6f, 15.6f); lineTo(20.5f, 20.5f)
        }
    }

    val History: ImageVector by lazy {
        stroked("History") {
            moveTo(4f, 12f)
            arcTo(8f, 8f, 0f, true, true, 6.4f, 17.7f)
            moveTo(4f, 7f); lineTo(4f, 12f); lineTo(9f, 12f)
            moveTo(12f, 8f); lineTo(12f, 12.2f); lineTo(15f, 14f)
        }
    }

    val Settings: ImageVector by lazy {
        stroked("Settings") {
            // Proper 6-tooth mechanical gear outline (distinct from sun/brightness icon)
            moveTo(9.8f, 3.2f); lineTo(14.2f, 3.2f); lineTo(14.8f, 6.2f)
            lineTo(16.6f, 7.2f); lineTo(19.5f, 6.1f); lineTo(21.7f, 9.9f)
            lineTo(19.3f, 11.9f); lineTo(19.3f, 12.1f); lineTo(21.7f, 14.1f)
            lineTo(19.5f, 17.9f); lineTo(16.6f, 16.8f); lineTo(14.8f, 17.8f)
            lineTo(14.2f, 20.8f); lineTo(9.8f, 20.8f); lineTo(9.2f, 17.8f)
            lineTo(7.4f, 16.8f); lineTo(4.5f, 17.9f); lineTo(2.3f, 14.1f)
            lineTo(4.7f, 12.1f); lineTo(4.7f, 11.9f); lineTo(2.3f, 9.9f)
            lineTo(4.5f, 6.1f); lineTo(7.4f, 7.2f); lineTo(9.2f, 6.2f)
            close()
            // Center axle hole
            moveTo(15.2f, 12f)
            arcTo(3.2f, 3.2f, 0f, false, true, 8.8f, 12f)
            arcTo(3.2f, 3.2f, 0f, false, true, 15.2f, 12f)
        }
    }

    val Shield: ImageVector by lazy {
        stroked("Shield") {
            moveTo(12f, 3f); lineTo(19f, 6f); lineTo(19f, 11.5f)
            curveTo(19f, 16.2f, 15.8f, 19.3f, 12f, 21f)
            curveTo(8.2f, 19.3f, 5f, 16.2f, 5f, 11.5f)
            lineTo(5f, 6f); close()
        }
    }

    val ShieldCheck: ImageVector by lazy {
        stroked("ShieldCheck") {
            moveTo(12f, 3f); lineTo(19f, 6f); lineTo(19f, 11.5f)
            curveTo(19f, 16.2f, 15.8f, 19.3f, 12f, 21f)
            curveTo(8.2f, 19.3f, 5f, 16.2f, 5f, 11.5f)
            lineTo(5f, 6f); close()
            moveTo(9f, 12f); lineTo(11.2f, 14.2f); lineTo(15.2f, 10f)
        }
    }

    val Alert: ImageVector by lazy {
        stroked("Alert") {
            moveTo(21f, 12f)
            arcTo(9f, 9f, 0f, false, true, 3f, 12f)
            arcTo(9f, 9f, 0f, false, true, 21f, 12f)
            moveTo(12f, 8f); lineTo(12f, 12.5f)
            moveTo(12f, 16f); lineTo(12f, 16.2f)
        }
    }

    val Warning: ImageVector by lazy {
        stroked("Warning") {
            moveTo(12f, 4f); lineTo(20.5f, 19.5f); lineTo(3.5f, 19.5f); close()
            moveTo(12f, 10f); lineTo(12f, 14f)
            moveTo(12f, 16.8f); lineTo(12f, 17f)
        }
    }

    val Copy: ImageVector by lazy {
        stroked("Copy") {
            moveTo(9f, 9f); lineTo(19f, 9f); lineTo(19f, 20f); lineTo(9f, 20f); close()
            moveTo(15f, 9f); lineTo(15f, 5f); lineTo(5f, 5f); lineTo(5f, 16f); lineTo(9f, 16f)
        }
    }

    val Trash: ImageVector by lazy {
        stroked("Trash") {
            moveTo(5f, 7f); lineTo(19f, 7f)
            moveTo(9f, 7f); lineTo(9f, 4.5f); lineTo(15f, 4.5f); lineTo(15f, 7f)
            moveTo(7f, 7f); lineTo(8f, 19.5f); lineTo(16f, 19.5f); lineTo(17f, 7f)
        }
    }

    val Refresh: ImageVector by lazy {
        stroked("Refresh") {
            moveTo(19f, 8f)
            arcTo(7.5f, 7.5f, 0f, true, false, 19.3f, 14f)
            moveTo(19f, 4f); lineTo(19f, 8.5f); lineTo(14.5f, 8.5f)
        }
    }

    val OpenExternal: ImageVector by lazy {
        stroked("OpenExternal") {
            moveTo(14f, 4f); lineTo(20f, 4f); lineTo(20f, 10f)
            moveTo(20f, 4f); lineTo(11f, 13f)
            moveTo(18f, 13.5f); lineTo(18f, 19.5f); lineTo(4.5f, 19.5f); lineTo(4.5f, 6f); lineTo(10.5f, 6f)
        }
    }

    val Cpu: ImageVector by lazy {
        stroked("Cpu") {
            moveTo(7f, 7f); lineTo(17f, 7f); lineTo(17f, 17f); lineTo(7f, 17f); close()
            moveTo(10f, 4f); lineTo(10f, 7f); moveTo(14f, 4f); lineTo(14f, 7f)
            moveTo(10f, 17f); lineTo(10f, 20f); moveTo(14f, 17f); lineTo(14f, 20f)
            moveTo(4f, 10f); lineTo(7f, 10f); moveTo(4f, 14f); lineTo(7f, 14f)
            moveTo(17f, 10f); lineTo(20f, 10f); moveTo(17f, 14f); lineTo(20f, 14f)
        }
    }

    val Phone: ImageVector by lazy {
        stroked("Phone") {
            moveTo(7f, 3.5f); lineTo(17f, 3.5f); lineTo(17f, 20.5f); lineTo(7f, 20.5f); close()
            moveTo(11f, 17.5f); lineTo(13f, 17.5f)
        }
    }

    val Storage: ImageVector by lazy {
        stroked("Storage") {
            moveTo(4f, 6f); lineTo(20f, 6f); lineTo(20f, 10.5f); lineTo(4f, 10.5f); close()
            moveTo(4f, 13.5f); lineTo(20f, 13.5f); lineTo(20f, 18f); lineTo(4f, 18f); close()
            moveTo(8f, 8.2f); lineTo(8.2f, 8.2f)
            moveTo(8f, 15.7f); lineTo(8.2f, 15.7f)
        }
    }

    val Globe: ImageVector by lazy {
        stroked("Globe") {
            moveTo(21f, 12f)
            arcTo(9f, 9f, 0f, false, true, 3f, 12f)
            arcTo(9f, 9f, 0f, false, true, 21f, 12f)
            moveTo(3.5f, 12f); lineTo(20.5f, 12f)
            moveTo(12f, 3f); curveTo(15f, 6.5f, 15f, 17.5f, 12f, 21f)
            moveTo(12f, 3f); curveTo(9f, 6.5f, 9f, 17.5f, 12f, 21f)
        }
    }

    val Wave: ImageVector by lazy {
        stroked("Wave") {
            moveTo(3f, 12f)
            curveTo(5.5f, 7f, 8.5f, 7f, 11f, 12f)
            curveTo(13.5f, 17f, 16.5f, 17f, 21f, 12f)
        }
    }

    val Palette: ImageVector by lazy {
        stroked("Palette") {
            moveTo(12f, 3.5f)
            arcTo(8.5f, 8.5f, 0f, true, false, 20.5f, 12f)
            curveTo(20.5f, 10.5f, 19f, 9.5f, 17.2f, 9.5f)
            lineTo(15.5f, 9.5f)
            arcTo(2f, 2f, 0f, false, true, 13.5f, 7.5f)
            curveTo(13.5f, 5.5f, 13f, 3.5f, 12f, 3.5f)
            moveTo(8f, 10.5f); lineTo(8.2f, 10.5f)
            moveTo(7.5f, 14.5f); lineTo(7.7f, 14.5f)
            moveTo(11f, 17f); lineTo(11.2f, 17f)
        }
    }

    val Sparkle: ImageVector by lazy {
        stroked("Sparkle") {
            moveTo(12f, 3.5f); lineTo(14f, 9.5f); lineTo(20f, 11.5f); lineTo(14f, 13.5f)
            lineTo(12f, 19.5f); lineTo(10f, 13.5f); lineTo(4f, 11.5f); lineTo(10f, 9.5f); close()
        }
    }

    val Key: ImageVector by lazy {
        stroked("Key") {
            moveTo(13f, 10f)
            arcTo(4f, 4f, 0f, true, true, 5f, 10f)
            arcTo(4f, 4f, 0f, true, true, 13f, 10f)
            moveTo(12.2f, 12.2f); lineTo(20f, 20f)
            moveTo(17f, 17f); lineTo(19.5f, 14.5f)
        }
    }

    val Speed: ImageVector by lazy {
        stroked("Speed") {
            moveTo(4f, 17f)
            arcTo(8.5f, 8.5f, 0f, true, true, 20f, 17f)
            moveTo(12f, 15f); lineTo(16.5f, 9.5f)
        }
    }

    val Eye: ImageVector by lazy {
        stroked("Eye") {
            moveTo(3f, 12f); curveTo(6f, 7f, 18f, 7f, 21f, 12f)
            curveTo(18f, 17f, 6f, 17f, 3f, 12f)
            moveTo(14.5f, 12f)
            arcTo(2.5f, 2.5f, 0f, false, true, 9.5f, 12f)
            arcTo(2.5f, 2.5f, 0f, false, true, 14.5f, 12f)
        }
    }

    val Info: ImageVector by lazy {
        stroked("Info") {
            moveTo(21f, 12f)
            arcTo(9f, 9f, 0f, false, true, 3f, 12f)
            arcTo(9f, 9f, 0f, false, true, 21f, 12f)
            moveTo(12f, 11f); lineTo(12f, 16f)
            moveTo(12f, 8f); lineTo(12f, 8.2f)
        }
    }

    val Fingerprint: ImageVector by lazy {
        stroked("Fingerprint") {
            moveTo(6f, 11f); arcTo(6f, 6f, 0f, false, true, 18f, 11f)
            moveTo(8.5f, 11f); arcTo(3.5f, 3.5f, 0f, false, true, 15.5f, 11f)
            moveTo(12f, 10.5f); lineTo(12f, 19f)
            moveTo(8.5f, 11f); lineTo(8.5f, 17.5f)
            moveTo(15.5f, 11f); lineTo(15.5f, 17.5f)
        }
    }

    val Broom: ImageVector by lazy {
        stroked("Broom") {
            moveTo(15f, 4f); lineTo(11f, 12f)
            moveTo(7f, 12f); lineTo(15f, 12f); lineTo(17.5f, 19.5f); lineTo(5f, 19.5f); close()
            moveTo(10f, 16.5f); lineTo(10f, 19.5f)
            moveTo(13.5f, 16.5f); lineTo(13.5f, 19.5f)
        }
    }

    val AndroidBox: ImageVector by lazy {
        stroked("AndroidBox") {
            moveTo(6f, 10f); arcTo(6f, 6f, 0f, false, true, 18f, 10f)
            moveTo(6f, 10f); lineTo(18f, 10f); lineTo(18f, 18.5f); lineTo(6f, 18.5f); close()
            moveTo(9f, 5.5f); lineTo(7.5f, 3.5f)
            moveTo(15f, 5.5f); lineTo(16.5f, 3.5f)
            moveTo(9.5f, 14f); lineTo(9.7f, 14f)
            moveTo(14.3f, 14f); lineTo(14.5f, 14f)
        }
    }

    val Puzzle: ImageVector by lazy {
        stroked("Puzzle") {
            moveTo(5f, 9f); lineTo(10f, 9f)
            arcTo(2f, 2f, 0f, true, true, 14f, 9f)
            lineTo(19f, 9f); lineTo(19f, 19f); lineTo(5f, 19f); close()
        }
    }

    val CheckAll: ImageVector by lazy {
        stroked("CheckAll") {
            moveTo(3.5f, 12.5f); lineTo(7.5f, 16.5f); lineTo(15f, 8f)
            moveTo(11f, 16.5f); lineTo(12.5f, 18f); lineTo(20.5f, 9f)
        }
    }
}
