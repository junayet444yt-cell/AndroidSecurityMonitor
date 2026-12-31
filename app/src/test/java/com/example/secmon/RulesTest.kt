package com.example.secmon

import com.example.secmon.detection.*
import org.junit.Assert.*
import org.junit.Test

class RulesTest {
    private val f = Finding("adb", Severity.Medium, "t", "a")

    @Test fun duplicatesAreSuppressed() {
        assertEquals(1, newFindings(listOf(f, f), emptySet()).size)
        assertTrue(newFindings(listOf(f), setOf("adb")).isEmpty())
    }

    @Test fun internetAloneIsNotFlagged() =
        assertTrue(permissionNotes(setOf("android.permission.INTERNET")).isEmpty())

    @Test fun sensitivePermissionCombinationIsExplained() {
        assertTrue(permissionNotes(setOf("android.permission.READ_SMS", "android.permission.INTERNET")).contains("Can read SMS and use the internet"))
    }

    @Test fun duplicateIdsAreCollapsed() {
        assertEquals(1, newFindings(listOf(f, f.copy(title = "other")), emptySet()).size)
    }
}
