package com.netnegahban.app

import com.netnegahban.app.core.data.OnboardingPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingPolicyTest {
    @Test
    fun noStoredFlagShowsOnboardingOnce() {
        assertTrue(OnboardingPolicy.shouldShowOnboarding(0))
        assertFalse(OnboardingPolicy.shouldShowOnboarding(OnboardingPolicy.CURRENT_VERSION))
    }

    @Test
    fun migrationFromMissingFlagToCurrentVersion() {
        // no-flag install -> default 0; finishing migration writes current version 1
        val stored = 0
        assertTrue(OnboardingPolicy.shouldShowOnboarding(stored))
        val migrated = OnboardingPolicy.CURRENT_VERSION
        assertFalse(OnboardingPolicy.shouldShowOnboarding(migrated))
        assertEquals(1, migrated)
    }

    @Test
    fun stepSanitizationAndLastStep() {
        assertEquals(0, OnboardingPolicy.sanitizeStep(-5))
        assertEquals(2, OnboardingPolicy.sanitizeStep(99))
        assertTrue(OnboardingPolicy.isLastStep(2))
        assertFalse(OnboardingPolicy.isLastStep(1))
        assertEquals(3, OnboardingPolicy.STEP_COUNT)
    }
}
