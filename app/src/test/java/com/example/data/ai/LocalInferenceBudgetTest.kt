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
