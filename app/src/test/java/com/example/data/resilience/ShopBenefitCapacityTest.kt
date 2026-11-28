package com.example.data.resilience

import com.example.data.model.ShopCatalog
import org.junit.Assert.*
import org.junit.Test

class ShopBenefitCapacityTest {
    @Test fun purchasesCannotDiscardPartOfAnAdvantage() {
        assertNull(EduCoinLedgerGuard.validateBenefitCapacity("ventaja_pistas", 497, 0, 0))
        assertNotNull(EduCoinLedgerGuard.validateBenefitCapacity("ventaja_pistas", 498, 0, 0))
        assertNull(EduCoinLedgerGuard.validateBenefitCapacity("ventaja_xp_2x", 0, 97, 0))
        assertNotNull(EduCoinLedgerGuard.validateBenefitCapacity("ventaja_xp_2x", 0, 98, 0))
        assertNull(EduCoinLedgerGuard.validateBenefitCapacity("ventaja_protector_racha", 0, 0, 99))
        assertNotNull(EduCoinLedgerGuard.validateBenefitCapacity("ventaja_protector_racha", 0, 0, 100))
    }

    @Test fun acceleratorOnlyExpiresAfterLessons() {
        assertEquals(3L, EduCoinLedgerGuard.multiplierAfterAssessment(3, false))
        assertEquals(2L, EduCoinLedgerGuard.multiplierAfterAssessment(3, true))
        assertEquals(0L, EduCoinLedgerGuard.multiplierAfterAssessment(1, true))
        assertEquals(0L, EduCoinLedgerGuard.multiplierAfterAssessment(0, true))
    }

    @Test fun rejectsAlteredPricesAndFullInventory() {
        val item = requireNotNull(ShopCatalog.byId("ventaja_xp_2x"))
        assertNull(EduCoinLedgerGuard.validatePurchase(100, item, 0))
        assertNotNull(EduCoinLedgerGuard.validatePurchase(100, item.copy(price = 1), 0))
        assertNotNull(EduCoinLedgerGuard.validatePurchase(100, item, 999))
        val cosmetic = requireNotNull(ShopCatalog.byId("ventaja_animacion_mascota"))
        assertNotNull(EduCoinLedgerGuard.validatePurchase(1000, cosmetic, 1))
    }
}
