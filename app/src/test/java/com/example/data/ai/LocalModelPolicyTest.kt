package com.example.data.ai

import org.junit.Assert.*
import org.junit.Test

class LocalModelPolicyTest {
    private val approved = LocalModelPolicy.candidates.map { it.modelId }.toSet()

    @Test fun selectsSmallCandidateOnTwoGiBWhenMemoryAllows() {
        val phone = LocalModelPolicy.Resources(1800, 1200, 256, 3000, false, true)
        assertEquals("Qwen/Qwen2.5-0.5B-Instruct", LocalModelPolicy.choose(phone, approved)?.modelId)
        assertNull(LocalModelPolicy.choose(phone.copy(availableMiB = 600), approved))
    }

    @Test fun selectsLargestEligibleCandidateAndFallsBackUnderPressure() {
        val phone = LocalModelPolicy.Resources(7400, 5000, 300, 6000, false, true)
        assertEquals("Qwen/Qwen3-4B-Instruct-2507", LocalModelPolicy.choose(phone, approved)?.modelId)
        assertEquals("Qwen/Qwen2.5-1.5B-Instruct",
            LocalModelPolicy.choose(phone.copy(availableMiB = 3000), approved)?.modelId)
        assertEquals("Qwen/Qwen2.5-0.5B-Instruct",
            LocalModelPolicy.choose(phone.copy(freeStorageMiB = 1000), approved)?.modelId)
    }

    @Test fun rejectsUnverifiedModelsOrUnsupportedResources() {
        val phone = LocalModelPolicy.Resources(7400, 5000, 300, 6000, false, true)
        assertNull(LocalModelPolicy.choose(phone, emptySet()))
        assertNull(LocalModelPolicy.choose(phone.copy(lowMemory = true), approved))
        assertNull(LocalModelPolicy.choose(phone.copy(supported64BitAbi = false), approved))
        assertNull(LocalModelPolicy.choose(phone.copy(availableMiB = 8000), approved))
    }
}
