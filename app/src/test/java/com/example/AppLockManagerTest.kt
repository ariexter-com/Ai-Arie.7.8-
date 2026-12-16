package com.example

import com.example.security.AppLockManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockManagerTest {

    @Test
    fun autoLockTimeoutIsTwentySeconds() {
        assertEquals(20_000L, AppLockManager.AUTO_LOCK_TIMEOUT_MS)
    }

    @Test
    fun verifyCredentialsAcceptsConfiguredAccountAndPassword() {
        assertTrue(AppLockManager.verifyCredentials("Ari905771@gmail.com", "261105GHN3X5CC"))
        assertTrue(AppLockManager.verifyCredentials("ari905771@gmail.com", "pw261105GHN3X5CC"))
        assertTrue(AppLockManager.verifyCredentials("  Ari905771@gmail.com ", "261105GHN3X5CC"))
    }

    @Test
    fun verifyCredentialsRejectsInvalidCredentials() {
        assertFalse(AppLockManager.verifyCredentials("wrong@gmail.com", "261105GHN3X5CC"))
        assertFalse(AppLockManager.verifyCredentials("Ari905771@gmail.com", "wrong_pw"))
        assertFalse(AppLockManager.verifyCredentials("", ""))
    }
}
