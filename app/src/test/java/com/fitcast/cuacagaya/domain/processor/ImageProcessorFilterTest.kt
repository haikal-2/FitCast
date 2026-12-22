package com.fitcast.cuacagaya.domain.processor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageProcessorFilterTest {

    @Test
    fun `filterOpaquePixels excludes transparent and semi-transparent pixels`() {
        val transparent = 0x00FF0000
        val semiTransparent = 0x7F00FF00
        val edgeSemi = 0x9F0000FF.toInt()
        val opaqueGreen = 0xFF3D5A40.toInt()
        val thresholdOpaque = (0xA0 shl 24) or 0x123456

        val result = ImageProcessor.filterOpaquePixels(
            intArrayOf(transparent, semiTransparent, edgeSemi, opaqueGreen, thresholdOpaque)
        )

        assertEquals(2, result.size)
        assertEquals(0xFF3D5A40.toInt(), result[0])
        assertEquals(0xFF123456.toInt(), result[1])
    }

    @Test
    fun `filterOpaquePixels returns empty array when all pixels are transparent`() {
        val result = ImageProcessor.filterOpaquePixels(
            intArrayOf(0x00000000, 0x10FFFFFF, 0x55AA3322)
        )
        assertTrue(result.isEmpty())
    }
}
