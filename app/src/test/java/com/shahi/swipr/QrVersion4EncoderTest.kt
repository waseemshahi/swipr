package com.shahi.swipr

import com.shahi.swipr.domain.model.AppSettings
import com.shahi.swipr.ui.components.QrVersion4Encoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QrVersion4EncoderTest {

    @Test
    fun `encodes upi uri into valid 33x33 qr matrix`() {
        val matrix = QrVersion4Encoder.encode("upi://pay?pa=waseemshahi@ybl&pn=Shahi&cu=INR")
        assertEquals(33, matrix.size)
        matrix.forEach { row -> assertEquals(33, row.size) }

        // Top-left finder pattern outer & inner rings
        assertTrue(matrix[0][0])
        assertTrue(matrix[6][6])
        assertTrue(matrix[3][3])
        assertFalse(matrix[1][1])

        // Top-right and bottom-left finder centers
        assertTrue(matrix[3][29])
        assertTrue(matrix[29][3])

        // Alignment pattern at (26, 26)
        assertTrue(matrix[26][26])
        assertFalse(matrix[25][25])

        // Dark module at (25, 8)
        assertTrue(matrix[25][8])
    }

    @Test
    fun `pitch black dark defaults to false`() {
        assertFalse(AppSettings().pitchBlackDark)
    }
}
