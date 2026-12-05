package com.shahi.swipr

import com.shahi.swipr.domain.model.HexColorParser
import com.shahi.swipr.domain.model.HexValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HexColorParserTest {

    @Test
    fun `accepts six digit hex with hash`() {
        val result = HexColorParser.validate("#ff5500")
        assertTrue(result is HexValidationResult.Valid)
        assertEquals("#FF5500", (result as HexValidationResult.Valid).normalizedHex)
    }

    @Test
    fun `accepts six digit hex without hash`() {
        val result = HexColorParser.validate("2979ff")
        assertTrue(result is HexValidationResult.Valid)
        assertEquals("#2979FF", (result as HexValidationResult.Valid).normalizedHex)
    }

    @Test
    fun `rejects invalid length and invalid characters`() {
        assertTrue(HexColorParser.validate("") is HexValidationResult.Invalid)
        assertTrue(HexColorParser.validate("#FFF") is HexValidationResult.Invalid)
        assertTrue(HexColorParser.validate("#12345G") is HexValidationResult.Invalid)
        assertTrue(HexColorParser.validate("#1234567") is HexValidationResult.Invalid)
    }
}
