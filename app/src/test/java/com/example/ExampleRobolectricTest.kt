package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ai.PlaceholderSemanticForensicAiRepository
import com.example.forensics.ForensicSampleGenerator
import com.example.forensics.MultiCueForensicEngine
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("VeriLens", appName)
    }

    @Test
    fun `multi cue forensic engine distinguishes authentic vs forged vs synthetic samples`() = runTest {
        val engine = MultiCueForensicEngine(PlaceholderSemanticForensicAiRepository())
        val samples = ForensicSampleGenerator.generateLabSamples()
        assertEquals(3, samples.size)

        val authenticReport = engine.analyzeImage(
            bitmap = samples[0].bitmap,
            displayName = samples[0].fileName,
            format = samples[0].format,
        )
        val forgedReport = engine.analyzeImage(
            bitmap = samples[1].bitmap,
            displayName = samples[1].fileName,
            format = samples[1].format,
        )
        val syntheticReport = engine.analyzeImage(
            bitmap = samples[2].bitmap,
            displayName = samples[2].fileName,
            format = samples[2].format,
        )

        // Probabilities always sum to 100%
        assertEquals(100, authenticReport.authenticPercent + authenticReport.manipulatedPercent)
        assertEquals(100, forgedReport.authenticPercent + forgedReport.manipulatedPercent)
        assertEquals(100, syntheticReport.authenticPercent + syntheticReport.manipulatedPercent)

        // Forged and synthetic samples should score clearly higher manipulation probability than authentic baseline
        assertTrue(
            "Expected forged (${forgedReport.manipulatedPercent}%) > authentic (${authenticReport.manipulatedPercent}%)",
            forgedReport.manipulatedPercent > authenticReport.manipulatedPercent + 15,
        )
        assertTrue(
            "Expected synthetic (${syntheticReport.manipulatedPercent}%) > authentic (${authenticReport.manipulatedPercent}%)",
            syntheticReport.manipulatedPercent > authenticReport.manipulatedPercent + 15,
        )
        assertTrue("Expected placeholder AI notice", authenticReport.semanticAi.isPlaceholder)
    }
}
