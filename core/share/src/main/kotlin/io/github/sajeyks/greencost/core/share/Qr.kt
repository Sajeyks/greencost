package io.github.sajeyks.greencost.core.share

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/** QR modules for [text]: true = dark. Drawn by the card itself so it stays sharp at any size. */
internal fun qrModules(text: String): List<BooleanArray> {
    val matrix = QRCodeWriter().encode(
        text,
        BarcodeFormat.QR_CODE,
        0,
        0,
        mapOf(EncodeHintType.MARGIN to 0, EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M),
    )
    return List(matrix.height) { y -> BooleanArray(matrix.width) { x -> matrix.get(x, y) } }
}
