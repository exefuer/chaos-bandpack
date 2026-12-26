package com.chaos.bandpack.data.icon
import java.nio.ByteBuffer
import java.nio.ByteOrder
/** N67 LVGL raw BGRA8888: 4-byte header, cf=5. */
object LvglIconCodec {
    data class Image(val width: Int, val height: Int, val pixels: IntArray)
    fun header(w: Int, h: Int, cf: Int, flags: Int, stride: Int): ByteArray {
        require(w in 1..512 && h in 1..512 && cf == 5 && flags == 0 && stride == w * 4)
        return ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(5 or (w shl 10) or (h shl 21)).array()
    }
    fun bgra(pixels: IntArray, w: Int, h: Int): ByteArray {
        require(pixels.size == w * h)
        return ByteBuffer.allocate(4 + pixels.size * 4).order(ByteOrder.LITTLE_ENDIAN).apply {
            put(header(w, h, 5, 0, w * 4)); pixels.forEach { putInt(it) }
        }.array()
    }
    fun decode(bin: ByteArray): Image {
        require(bin.size >= 4) { "N67 图像头不完整" }
        val input = ByteBuffer.wrap(bin).order(ByteOrder.LITTLE_ENDIAN)
        val word = input.getInt(0)
        val w = (word ushr 10) and 2047; val h = (word ushr 21) and 2047
        require((word and 1023) == 5 && w in 1..512 && h in 1..512 && bin.size == 4 + w * h * 4) { "不是完整的 N67 BGRA 图像" }
        return Image(w, h, IntArray(w * h) { input.getInt(4 + it * 4) })
    }
}
