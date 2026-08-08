package com.stockflow.app

import com.stockflow.app.ocr.EntryParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EntryParserTest {

    @Test
    fun `parses leading quantity and marked price`() {
        val entry = EntryParser.parseLine("12 x Bolt M8 @ 4.50")!!
        assertEquals("Bolt M8", entry.name)
        assertEquals(12, entry.quantity)
        assertEquals(4.50, entry.price, 0.001)
    }

    @Test
    fun `parses trailing quantity marker`() {
        val entry = EntryParser.parseLine("Paint tin white x3")!!
        assertEquals("Paint tin white", entry.name)
        assertEquals(3, entry.quantity)
    }

    @Test
    fun `extracts sku token`() {
        val entry = EntryParser.parseLine("SKU-201 Paint tin 3")!!
        assertEquals("SKU-201", entry.sku)
        assertEquals("Paint tin", entry.name)
        assertEquals(3, entry.quantity)
    }

    @Test
    fun `treats decimal as price and integer as quantity`() {
        val entry = EntryParser.parseLine("Copper pipe 6 12.75")!!
        assertEquals("Copper pipe", entry.name)
        assertEquals(6, entry.quantity)
        assertEquals(12.75, entry.price, 0.001)
    }

    @Test
    fun `defaults quantity to one`() {
        val entry = EntryParser.parseLine("Hammer")!!
        assertEquals(1, entry.quantity)
        assertEquals(0.0, entry.price, 0.001)
    }

    @Test
    fun `drops noise lines`() {
        assertEquals(null, EntryParser.parseLine("-----"))
        assertEquals(null, EntryParser.parseLine("  "))
        assertEquals(null, EntryParser.parseLine("42"))
    }

    @Test
    fun `parses a multi line scan`() {
        val text = """
            12 x Bolt M8 @ 4.50
            ----
            SKU-201 Paint tin 3
            Hammer
        """.trimIndent()
        val entries = EntryParser.parse(text)
        assertEquals(3, entries.size)
        assertTrue(entries.all { it.name.isNotBlank() })
    }
}
