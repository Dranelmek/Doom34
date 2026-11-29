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

    @Test
    fun `parses pasted credentials line`() {
        val c = CredentialParser.parse("&api_key=abc123DEF&user_id=987654")
        assertEquals("987654", c?.userId)
        assertEquals("abc123DEF", c?.apiKey)
    }

    @Test
    fun `plain values are not treated as a pasted line`() {
        assertNull(CredentialParser.parse("987654"))
    }
}
