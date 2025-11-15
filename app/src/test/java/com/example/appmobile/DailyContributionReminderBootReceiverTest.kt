package com.example.appmobile

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import io.mockk.every
import io.mockk.just
import io.mockk.mockkObject
import io.mockk.runs
import io.mockk.unmockkObject
import io.mockk.verify
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DailyContributionReminderBootReceiverTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("notification_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        mockkObject(DailyContributionReminderScheduler)
    }

    @After
    fun tearDown() {
        unmockkObject(DailyContributionReminderScheduler)
    }

    @Test
    fun `schedules reminders on boot when daily reminders enabled`() {
        NotificationPreferences.setDailyRemindersEnabled(context, true)
        every { DailyContributionReminderScheduler.scheduleDailyReminders(any()) } just runs

        val receiver = DailyContributionReminderBootReceiver()
        val intent = Intent(Intent.ACTION_BOOT_COMPLETED)

        receiver.onReceive(context, intent)

        verify(exactly = 1) { DailyContributionReminderScheduler.scheduleDailyReminders(context) }
    }
}
