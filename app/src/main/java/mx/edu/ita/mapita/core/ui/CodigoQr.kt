package mx.edu.ita.mapita.core.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

/** Código QR generado en el teléfono con ZXing (sin internet). Siempre negro sobre blanco para que se lea bien. */
@Composable
fun CodigoQr(contenido: String, contentDescription: String, modifier: Modifier = Modifier, tamano: Dp = 240.dp) {
    val imagen = remember(contenido) {
        val matriz = QRCodeWriter().encode(contenido, BarcodeFormat.QR_CODE, 0, 0, mapOf(EncodeHintType.MARGIN to 1))
        val bmp = Bitmap.createBitmap(matriz.width, matriz.height, Bitmap.Config.ARGB_8888)
        for (x in 0 until matriz.width) for (y in 0 until matriz.height) {
            bmp.setPixel(x, y, if (matriz[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
        }
        bmp.asImageBitmap()
    }
    Image(
        bitmap = imagen,
        contentDescription = contentDescription,
        filterQuality = FilterQuality.None,
        modifier = modifier.background(Color.White).padding(8.dp).size(tamano),
    )
}
