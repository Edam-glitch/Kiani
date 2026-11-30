package com.example.data.ai

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class LocalInferenceBudgetTest {
    private val mib = 1048576L
    @Test fun memoryAndAbiAreCheckedBeforeInference() {
        val memory = LocalInferenceBudget.Memory(1800,1300,256,false,true)
        assertTrue(LocalInferenceBudget.allows(memory,200*mib,1600))
        assertFalse(LocalInferenceBudget.allows(memory.copy(availableMiB=800),200*mib,1600))
        assertFalse(LocalInferenceBudget.allows(memory.copy(lowMemory=true),200*mib,1600))
        assertFalse(LocalInferenceBudget.allows(memory.copy(supportedAbi=false),200*mib,1600))
        assertFalse(LocalInferenceBudget.allows(memory,Long.MAX_VALUE,1600))
        assertFalse(LocalInferenceBudget.allows(memory,200*mib,2000))
    }
    @Test fun largerInstalledTierOnlyWhenMemoryPermits() {
        data class Tier(val id: String, val bytes: Long, val ram: Long)
        val small = Tier("small",200*mib,1600)
        val medium = Tier("medium",800*mib,3000)
        val large = Tier("large",2500*mib,6000)
        val models = listOf(large,small,medium)
        fun select(memory: LocalInferenceBudget.Memory, installed: List<Tier> = models) =
            LocalInferenceBudget.bestInstalled(memory,installed,{it.bytes},{it.ram},{it.id})
        val roomy = LocalInferenceBudget.Memory(8000,6500,512,false,true)
        assertEquals(large,select(roomy))
        assertEquals(medium,select(roomy.copy(availableMiB=2500)))
        assertEquals(small,select(LocalInferenceBudget.Memory(1800,1300,256,false,true)))
        assertNull(select(roomy.copy(lowMemory=true)))
        assertEquals(small,select(roomy,listOf(small)))
        assertEquals(medium,select(roomy,listOf(medium,medium.copy(id="z"))))
    }
    @Test fun randomizedAdmissionAndDownloadLimits() {
        val rng = Random(21)
        repeat(20000) {
            val total = rng.nextLong(1000,16000)
            val available = rng.nextLong(0,total+1)
            val size = rng.nextLong(1,8193)*mib
            val m = LocalInferenceBudget.Memory(total,available,rng.nextLong(256,1000),false,true)
            val minimum = rng.nextLong(1000,8000)
            if (LocalInferenceBudget.allows(m,size,minimum)) {
                assertTrue(LocalInferenceBudget.allows(m.copy(availableMiB=total),size,minimum))
                assertFalse(LocalInferenceBudget.allows(m.copy(lowMemory=true),size,minimum))
            }
            val required = size*2+256*mib
            assertTrue(LocalInferenceBudget.allowsDownload(required,size))
            assertFalse(LocalInferenceBudget.allowsDownload(required-1,size))
        }
    }
}
