package com.example.data.sync

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.security.KeyStore
import java.util.UUID

/** Uses isolated aliases on Android and leaves the student's vault untouched. */
@RunWith(AndroidJUnit4::class)
class EducationKeystoreDeviceTest {
    @Test fun providerKeepsKeysNonExportableAndSupportsRecoveryWithANewKey() {
        val source = "kiani_test_education_${UUID.randomUUID()}"
        val destination = "kiani_test_education_${UUID.randomUUID()}"
        val keystore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val context = "fixture-student:diagnostic:checkpoint:2"
        val fixture = "Diagnóstico ficticio"
        try {
            assertTrue(runCatching { KeystoreSyncVault(source).open(context, "0".repeat(56)) }.isFailure)
            assertFalse(keystore.containsAlias(source))
            val oldCiphertext = KeystoreSyncVault(source).seal(context, fixture)
            assertNull(keystore.getKey(source, null).encoded)
            assertEquals(fixture, KeystoreSyncVault(source).open(context, oldCiphertext))
            assertTrue(runCatching { KeystoreSyncVault(source).open("other:$context", oldCiphertext) }.isFailure)

            val recovered = KeystoreSyncVault(destination).seal(context, fixture)
            assertNull(keystore.getKey(destination, null).encoded)
            assertTrue(runCatching { KeystoreSyncVault(destination).open(context, oldCiphertext) }.isFailure)
            assertEquals(fixture, KeystoreSyncVault(destination).open(context, recovered))
        } finally {
            keystore.deleteEntry(source)
            keystore.deleteEntry(destination)
        }
    }
}
