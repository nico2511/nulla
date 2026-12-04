package dev.octoshrimpy.quik.camerapill

import dev.octoshrimpy.quik.camerapill.CameraPillBridgeImpl
import dev.octoshrimpy.quik.feature.camerapill.CameraPillDebugScenario
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.manager.ActiveConversationManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = android.app.Application::class, manifest = Config.NONE)
class CameraPillDebugScenarioTest {

    private lateinit var bridge: CameraPillBridgeImpl

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val active = mock(ActiveConversationManager::class.java)
        bridge = CameraPillBridgeImpl(context, active)
    }

    @Test
    fun eachScenario_reachesExpectedPhase() {
        CameraPillDebugScenario.values().forEach { scenario ->
            bridge.forceRest()
            scenario.apply(bridge)
            bridge.tick()
            assertEquals(
                scenario.name,
                scenario.expectedPhase(),
                bridge.state.blockingFirst().phase,
            )
        }
    }
}