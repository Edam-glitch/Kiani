package com.example

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import org.junit.Assert.*
import org.junit.Test

class AccountViewModelsTest {
    private class Session : ViewModel() {
        var cleared = false
        override fun onCleared() { cleared = true }
    }

    @Test fun switchingOrSigningOutClearsThePreviousAccountStore() {
        val accounts = AccountViewModels()
        val factory = viewModelFactory { initializer { Session() } }
        fun session(uid: String) = ViewModelProvider.create(accounts.forAccount(uid), factory)[Session::class]

        val alice = session("alice")
        assertSame(alice, session("alice"))
        val bob = session("bob")
        assertTrue(alice.cleared)
        assertNotSame(alice, bob)
        accounts.forAccount(null)
        assertTrue(bob.cleared)
        assertNotSame(alice, session("alice"))
    }
}
