package com.example.atelier

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.PetStage
import com.example.data.model.ShopCategory
import com.example.data.model.ShopItem
import com.example.data.model.VirtualPet
import com.example.ui.components.atelier.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w432dp-h912dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MochiAtelierComposeTest {
    @get:Rule val compose = createComposeRule()

    @Test fun searchesPreviewsAndRequiresExplicitPurchaseConfirmation() {
        val id = "v2_accesorio_03"
        val listing = ShopItem(id, "Gafas cuadradas", "Descripción validada", 90L, ShopCategory.ACCESORIO, false, "")
        val calls = mutableListOf<ShopItem>()
        compose.setContent {
            MochiAtelier(VirtualPet(userId = "atelier-test", stage = PetStage.BEBE.key), "atelier-test",
                100L, listOf(listing), emptyList(), { calls += it }, {}, {})
        }
        compose.waitUntil(10_000L) {
            compose.onAllNodesWithTag("atelier_search").fetchSemanticsNodes().isNotEmpty()
        }
        if (System.getenv("KIANI_ATELIER_EVIDENCE") != null) {
            capture("android-catalog.png") { requireNotNull(ShadowDialog.getLatestDialog().window).decorView }
        }
        compose.onNodeWithTag("atelier_search").performTextInput("gafas cuadradas")
        compose.onNodeWithTag("atelier_grid").performScrollToNode(hasTestTag("atelier_item_$id"))
        compose.onNodeWithTag("atelier_item_$id").performClick()
        compose.onNodeWithText("Comprar · 90 Koins").performClick()
        assertTrue(calls.isEmpty())
        compose.onNodeWithText("Cancelar", substring = false).performClick()
        assertTrue(calls.isEmpty())
        compose.onNodeWithTag("atelier_item_$id").performClick()
        compose.onNodeWithText("Comprar · 90 Koins").performClick()
        compose.onNodeWithText("Confirmar", substring = false).performClick()
        assertEquals(listOf(listing), calls)
    }

    @Test fun catalogAndSavedLooksAreLocalAndProfileScoped() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val catalog = readAtelierCatalog(context, emptyList())
        val look = AtelierLook().tryOn(catalog.byId.getValue("v2_mueble_23"))
        val first = AtelierLooksStore(context, "atelier-first")
        val second = AtelierLooksStore(context, "atelier-second")
        first.write(listOf(look), catalog)
        assertEquals(176, catalog.items.size)
        assertEquals(10, catalog.collections.size)
        assertEquals(listOf(look), AtelierLooksStore(context, "atelier-first").read(catalog))
        assertTrue(second.read(catalog).isEmpty())
    }

    @Test fun rendersOriginalStageWithSixCompatibleLayers() {
        lateinit var root: View
        compose.setContent {
            val view = LocalView.current
            SideEffect { root = view.rootView }
            AtelierStage(VirtualPet(userId = "atelier-test", stage = PetStage.BEBE.key),
                AtelierLook(mapOf(
                    AtelierSlot.HAIR to "v2_cabello_07", AtelierSlot.GARMENT to "v2_ropa_19",
                    AtelierSlot.FACE to "v2_accesorio_03", AtelierSlot.HEAD to "v2_accesorio_08",
                    AtelierSlot.BACK to "v2_accesorio_25", AtelierSlot.ROOM to "v2_mueble_23",
                )), replay = 0, animate = false)
        }
        compose.onNodeWithText("Estudio de prueba").assertIsDisplayed()
        capture("android-atelier.png") { root }
    }

    private fun capture(name: String, view: () -> View) {
        val output = System.getenv("KIANI_ATELIER_EVIDENCE") ?: return
        val bitmap = compose.runOnIdle {
            val root = view()
            Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888).apply {
                root.draw(Canvas(this))
            }
        }
        File(output).mkdirs()
        File(output, name).outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
