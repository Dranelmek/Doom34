package com.doom34.app

import com.doom34.app.data.api.HtmlEntities
import com.doom34.app.data.model.TagSuggestion
import org.junit.Assert.assertEquals
import org.junit.Test

class HtmlEntitiesTest {

    @Test
    fun `decodes the apostrophe seen in real autocomplete data`() {
        assertEquals("frieren_beyond_journey's_end", HtmlEntities.decode("frieren_beyond_journey&#039;s_end"))
    }

    @Test
    fun `decodes named and hex entities`() {
        assertEquals("a&b \"c\" <d> 'e'", HtmlEntities.decode("a&amp;b &quot;c&quot; &lt;d&gt; &apos;e&#x27;"))
    }

    @Test
    fun `decodes exactly one level, so double-escaped junk tags stay distinct`() {
        // Real autocomplete data: the main tag and a junk duplicate that was escaped twice.
        assertEquals("frieren_beyond_journey's_end", HtmlEntities.decode("frieren_beyond_journey&#039;s_end"))
        assertEquals("frieren_beyond_journey&#039;s_end", HtmlEntities.decode("frieren_beyond_journey&amp;#039;s_end"))
    }

    @Test
    fun `leaves plain text and unknown entities alone`() {
        assertEquals("frieren", HtmlEntities.decode("frieren"))
        assertEquals("a&nbsp;b & c", HtmlEntities.decode("a&nbsp;b & c"))
    }

    @Test
    fun `suggestions are decoded`() {
        assertEquals("frieren_beyond_journey's_end", TagSuggestion.from("frieren_beyond_journey&#039;s_end", "x (5)").tag)
    }
}
