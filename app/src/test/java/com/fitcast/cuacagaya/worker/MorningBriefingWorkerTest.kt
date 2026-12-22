package com.fitcast.cuacagaya.worker

import org.junit.Assert.assertEquals
import org.junit.Test

class MorningBriefingWorkerTest {

    @Test
    fun `greetingForHour matches Indonesian time-of-day periods`() {
        assertEquals("Selamat Pagi", MorningBriefingWorker.greetingForHour(6))
        assertEquals("Selamat Pagi", MorningBriefingWorker.greetingForHour(10))
        assertEquals("Selamat Siang", MorningBriefingWorker.greetingForHour(12))
        assertEquals("Selamat Sore", MorningBriefingWorker.greetingForHour(16))
        assertEquals("Selamat Malam", MorningBriefingWorker.greetingForHour(20))
        assertEquals("Selamat Malam", MorningBriefingWorker.greetingForHour(2))
    }
}
