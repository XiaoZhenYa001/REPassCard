package com.example.passcard.ui.components

import com.example.passcard.data.PasswordSearchField
import com.example.passcard.data.PasswordSearchSyntax
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PasswordSearchBarTest {
    @Test fun selectingAndChangingFieldPreservesTheSearchTerm() {
        val usernameQuery = queryWithSearchField("hello world", PasswordSearchField.USERNAME)
        assertEquals(PasswordSearchField.USERNAME, PasswordSearchSyntax.parse(usernameQuery).field)
        val emailQuery = queryWithSearchField(usernameQuery, PasswordSearchField.EMAIL)
        assertEquals("hello world", PasswordSearchSyntax.parse(emailQuery).keyword)
        assertEquals("hello world", queryWithSearchField(emailQuery, null))
    }

    @Test fun emptyFieldSelectionCanBeChangedOrCleared() {
        val query = queryWithSearchField("", PasswordSearchField.NAME)
        assertEquals(PasswordSearchField.NAME, selectedSearchField(query))
        assertEquals("/t email ", queryWithSearchField(query, PasswordSearchField.EMAIL))
        assertEquals("", queryWithSearchField(query, null))
        assertNull(selectedSearchField("ordinary search"))
    }
}
