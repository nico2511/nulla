/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.ondevice

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.f2prateek.rx.preferences2.RxSharedPreferences
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.injection.appComponent
import dev.octoshrimpy.quik.util.Preferences
import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = Application::class, manifest = Config.NONE)
class SessionThreadBinderBudgetTest {

    @Before
    fun initApp() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        try {
            appComponent.toString()
        } catch (_: UninitializedPropertyAccessException) {
            AppComponentManager.init(app)
        }
    }

    private fun testPrefs(): Preferences {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sharedPrefs = context.getSharedPreferences("binder_budget_test", Context.MODE_PRIVATE)
        val rxPrefs = RxSharedPreferences.create(sharedPrefs)
        return Preferences(context, rxPrefs, sharedPrefs).also {
            it.onDeviceDetection.set(true)
        }
    }

    @Test
    fun detectMessage_cacheLimitsEnricherCalls() {
        val calls = AtomicInteger()
        val enricher = Mockito.mock(TextClassificationEnricher::class.java)
        Mockito.`when`(enricher.enrich(Mockito.anyString())).thenAnswer {
            calls.incrementAndGet()
            emptyList<dev.octoshrimpy.quik.model.ondevice.DetectionEntity>()
        }
        val service = OnDeviceDetectionService(enricher, testPrefs())
        val text = "digicode 4829B pour la porte"
        service.detectMessage(1, text)
        service.detectMessage(1, text)
        assertEquals(1, calls.get())
    }

    @Test
    fun analyzeThreadBatch_onePassPerMessage() {
        val calls = AtomicInteger()
        val enricher = Mockito.mock(TextClassificationEnricher::class.java)
        Mockito.`when`(enricher.enrich(Mockito.anyString())).thenAnswer {
            calls.incrementAndGet()
            emptyList<dev.octoshrimpy.quik.model.ondevice.DetectionEntity>()
        }
        val service = OnDeviceDetectionService(enricher, testPrefs())
        val snapshots = (1..400).map { id ->
            OnDeviceMessageSnapshot(
                messageId = id.toLong(),
                text = "Message $id sans lien",
                dateMillis = 1_700_000_000_000L + id,
            )
        }
        val result = service.analyzeThreadBatch(snapshots, imageCount = 0)
        assertTrue(result.messageCount == 400)
        assertEquals(400, calls.get())
        File("/opt/cursor/artifacts/0.2.71").mkdirs()
        File("/opt/cursor/artifacts/0.2.71/session_binder_budget.txt").writeText(
            """
            messages=${result.messageCount}
            enricher_calls=${calls.get()}
            entity_count=${result.entityCount}
            capsules=${result.capsules.size}
            """.trimIndent(),
        )
    }
}