package com.example.passcard.ui.components

import com.example.passcard.data.PasswordSearch
import com.example.passcard.data.PasswordSearchField
import org.junit.Assert.assertEquals
import org.junit.Test

class PasswordSearchBarTest {
    @Test
    fun editingOrClearingKeywordPreservesSelectedField() {
        val selected = PasswordSearch(field = PasswordSearchField.WEBSITE)
        val typed = updateSearchKeyword(selected, "Example.test")
        assertEquals(selected.copy(keyword = "Example.test"), typed)
        assertEquals(selected, updateSearchKeyword(typed, ""))
    }

    @Test
    fun advancedInputSwitchesFieldAndLeavesOnlyTheKeyword() {
        assertEquals(
            PasswordSearch("example.test", PasswordSearchField.EMAIL),
            updateSearchKeyword(PasswordSearch(), "/t email example.test")
        )
    }
}
