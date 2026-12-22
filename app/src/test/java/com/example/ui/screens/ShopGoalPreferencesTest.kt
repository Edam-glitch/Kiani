package com.example.ui.screens

import android.content.Context
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShopGoalPreferencesTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val preferences get() = context.getSharedPreferences("kiani_shop_goals", Context.MODE_PRIVATE)

    @Test fun reopeningAndRemovingGoalsKeepsProfilesSeparate() {
        context.shopGoal("ana").select("fruta_lulo")
        assertNull(context.shopGoal("ana2").current())
        context.shopGoal("ana2").select("juguete_basico")
        assertEquals("fruta_lulo", context.shopGoal("ana").current())
        context.shopGoal("ana").select(null)
        assertFalse(preferences.contains("goal:ana"))
        assertNull(context.shopGoal("ana").current())
        assertEquals("juguete_basico", context.shopGoal("ana2").current())
    }

    @Test fun invalidPreferenceCanBeReplacedWithoutResettingTheShop() {
        preferences.edit().putInt("goal:ana", 4).apply()
        assertNull(context.shopGoal("ana").current())
        context.shopGoal("ana").select("comida_completa")
        assertEquals("comida_completa", context.shopGoal("ana").current())
    }
}
