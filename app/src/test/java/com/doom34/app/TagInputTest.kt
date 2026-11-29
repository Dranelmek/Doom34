package com.doom34.app

import com.doom34.app.data.model.TagInput
import com.doom34.app.data.model.TagSuggestion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TagInputTest {

    @Test
    fun `last term is the word being typed`() {
        assertEquals("fri", TagInput.lastTerm("fri"))
        assertEquals("ne", TagInput.lastTerm("frieren ne"))
        assertEquals("gor", TagInput.lastTerm("frieren -gor"))
        assertEquals("", TagInput.lastTerm("frieren "))
        assertEquals("", TagInput.lastTerm(""))
    }

    @Test
    fun `picking a suggestion replaces the typed word and adds a space`() {
        assertEquals("frieren ", TagInput.replaceLastTerm("fri", "frieren"))
        assertEquals("frieren neko ", TagInput.replaceLastTerm("frieren ne", "neko"))
        assertEquals("frieren -gore ", TagInput.replaceLastTerm("frieren -gor", "gore"))
    }

    @Test
    fun `count is read from the label`() {
        assertEquals(TagSuggestion("frieren", 12345), TagSuggestion.from("frieren", "frieren (12345)"))
        assertNull(TagSuggestion.from("x", "x").count)
    }
}
