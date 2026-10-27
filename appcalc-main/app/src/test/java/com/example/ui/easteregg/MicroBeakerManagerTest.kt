package com.example.ui.easteregg

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class MicroBeakerManagerTest {

    private lateinit var context: Context
    private lateinit var manager: MicroBeakerManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val prefs = context.getSharedPreferences("labcalc_beaker_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        manager = MicroBeakerManager(context)
    }

    @Test
    fun testDateFormatAndAnchorSelection() {
        val today = manager.getTodayDateString()
        assertTrue("Date should match YYYY-MM-DD pattern", today.matches(Regex("\\d{4}-\\d{2}-\\d{2}")))

        val anchor = manager.state.value.activeAnchor
        assertNotNull(anchor)
        assertTrue("Anchor should have a non-empty route", anchor.route.isNotEmpty())
    }

    @Test
    fun testInitialUncollectedState() {
        manager.refreshState()
        val state = manager.state.value
        assertFalse("Beaker should initially not be collected today", state.isCollectedToday)
        assertEquals(0, state.totalCollected)
        assertFalse(state.showRewardModal)
        assertNotNull(state.currentFact)
    }

    @Test
    fun testCollectBeakerSequenceAndPersistence() {
        val collected = manager.collectBeaker()
        assertTrue("First collection should succeed", collected)

        val state = manager.state.value
        assertTrue("State should now be marked as collected today", state.isCollectedToday)
        assertEquals(1, state.totalCollected)
        assertEquals(1, state.currentStreak)
        assertTrue("Reward modal should be triggered", state.showRewardModal)
        assertNotNull(state.currentFact)

        // Verify persistence in SharedPreferences under key labcalc_beaker_daily_seed
        val prefs = context.getSharedPreferences("labcalc_beaker_prefs", Context.MODE_PRIVATE)
        val savedSeed = prefs.getString(MicroBeakerManager.KEY_DAILY_SEED, null)
        assertEquals(manager.getTodayDateString(), savedSeed)

        // Second collect attempt on the same day should return false
        val secondCollect = manager.collectBeaker()
        assertFalse("Cannot collect multiple times on same day", secondCollect)

        // Dismiss modal
        manager.dismissRewardModal()
        assertFalse(manager.state.value.showRewardModal)
    }

    @Test
    fun testMicrochemistryFactsCatalogIntegrity() {
        val facts = MicrochemistryFactsCatalog.FACTS
        assertTrue("Facts catalog should have multiple entries", facts.size >= 5)

        facts.forEach { fact ->
            assertNotNull(fact.title)
            assertNotNull(fact.fact)
            assertNotNull(fact.microscalePrinciple)
            assertTrue("Fact text should be descriptive", fact.fact.length > 20)
        }

        val todayFact = MicrochemistryFactsCatalog.getFactForDate("2026-09-21")
        assertNotNull(todayFact)
    }

    @Test
    fun testAnchorPoolSafety() {
        val anchors = MicroBeakerAnchor.values()
        assertTrue(anchors.isNotEmpty())

        anchors.forEach { anchor ->
            assertNotNull(anchor.route)
            assertNotNull(anchor.toolName)
            assertNotNull(anchor.locationDescription)
            assertNotNull(anchor.alignment)
        }
    }
}
