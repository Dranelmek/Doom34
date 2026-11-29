package com.doom34.app

import com.doom34.app.data.api.CredentialParser
import com.doom34.app.data.api.Rule34ApiException
import com.doom34.app.ui.browse.LoadError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class ApiErrorsTest {

    @Test
    fun `missing authentication text is an auth error`() {
        val e = Rule34ApiException.fromErrorText("Missing authentication. Go to api.rule34.xxx for more information")
        assertTrue(e is Rule34ApiException.Authentication)
    }

    @Test
    fun `other error text is a generic api error`() {
        assertTrue(Rule34ApiException.fromErrorText("search down") is Rule34ApiException.Api)
    }

    @Test
    fun `auth error maps by whether credentials are saved`() {
        val e = Rule34ApiException.Authentication("Missing authentication")
        assertEquals(LoadError.NoCredentials, LoadError.from(e, hasCredentials = false))
        assertEquals(LoadError.CredentialsRejected, LoadError.from(e, hasCredentials = true))
    }

    @Test
    fun `io failure is a network error`() {
        assertEquals(LoadError.Network, LoadError.from(IOException("timeout"), hasCredentials = true))
    }

    private fun resolve(id: String, key: String) = CredentialParser.resolve(id, key)

    @Test
    fun `pasted line in api_key field fills both`() {
        assertEquals(CredentialParser.Parsed("987654", "abc123DEF"), resolve("", "&api_key=abc123DEF&user_id=987654"))
    }

    @Test
    fun `pasted line in user_id field fills both, any order`() {
        assertEquals(CredentialParser.Parsed("42", "f00d"), resolve("&user_id=42&api_key=f00d", ""))
    }

    @Test
    fun `html escaped, url encoded and colon formats`() {
        assertEquals(CredentialParser.Parsed("7", "k1"), resolve("", "&amp;api_key=k1&amp;user_id=7"))
        assertEquals(CredentialParser.Parsed("7", "k2"), resolve("", "%26api_key%3Dk2%26user_id%3D7"))
        assertEquals(CredentialParser.Parsed("7", "k3"), resolve("", "api_key: \"k3\" user_id: 7"))
    }

    @Test
    fun `plain values are used as-is`() {
        assertEquals(CredentialParser.Parsed("987654", "abcdef0123"), resolve(" 987654 ", " abcdef0123 "))
    }

    @Test
    fun `key-only paste reports missing user_id`() {
        assertEquals(CredentialParser.Parsed(null, "abc"), resolve("", "&api_key=abc"))
    }

    @Test
    fun `garbage gives nothing`() {
        val p = resolve("not a number", "has spaces and = signs")
        assertNull(p.userId)
        assertNull(p.apiKey)
    }
}
