package com.projectdetox.app.domain

import com.projectdetox.app.domain.model.DailyUsage
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardSummaryTest {

    private val instagram = "com.instagram.android"
    private val tiktok = "com.zhiliaoapp.musically"
    private val dayOne = LocalDate.of(2026, 11, 30)
    private val dayTwo = dayOne.plusDays(1)
    private val dayThree = dayOne.plusDays(2)

    private fun usage(date: LocalDate, packageName: String, count: Int): DailyUsage =
        DailyUsage(date = date, packageName = packageName, videoCount = count)

    @Test
    fun appBreakdownMengelompokkanPerPackage() {
        val result = DashboardSummary.appBreakdown(
            listOf(
                usage(dayOne, instagram, 3),
                usage(dayOne, instagram, 2),
                usage(dayOne, tiktok, 5),
            ),
        )

        assertEquals(2, result.size)
        assertEquals(5, result[0].videoCount)
        assertEquals(5, result[1].videoCount)
        assertEquals(listOf(instagram, tiktok), result.map { it.packageName })
    }

    @Test
    fun appBreakdownUrutMenurunBerdasarkanCount() {
        val result = DashboardSummary.appBreakdown(
            listOf(
                usage(dayOne, "com.a", 1),
                usage(dayOne, "com.b", 9),
                usage(dayOne, "com.c", 4),
            ),
        )

        assertEquals(listOf("com.b", "com.c", "com.a"), result.map { it.packageName })
    }

    @Test
    fun appBreakdownKosongJikaTidakAdaData() {
        assertTrue(DashboardSummary.appBreakdown(emptyList()).isEmpty())
    }

    @Test
    fun dailyTotalsMengisiTanggalKosongDenganNol() {
        val dates = listOf(dayOne, dayTwo, dayThree)
        val result = DashboardSummary.dailyTotals(
            usage = listOf(usage(dayTwo, instagram, 4)),
            dates = dates,
        )

        assertEquals(3, result.size)
        assertEquals(0, result[0].videoCount)
        assertEquals(4, result[1].videoCount)
        assertEquals(0, result[2].videoCount)
        assertEquals(dayOne, result[0].date)
        assertEquals(dayThree, result[2].date)
    }

    @Test
    fun dailyTotalsMenjumlahkanSemuaPackagePadaTanggalSama() {
        val result = DashboardSummary.dailyTotals(
            usage = listOf(
                usage(dayOne, instagram, 2),
                usage(dayOne, tiktok, 3),
            ),
            dates = listOf(dayOne),
        )

        assertEquals(5, result[0].videoCount)
    }

    @Test
    fun periodSummaryHanyaMenjumlahkanRentangTanggal() {
        val outside = dayOne.minusDays(1)
        val after = dayThree.plusDays(1)
        val usage = listOf(
            usage(outside, instagram, 100),
            usage(dayOne, instagram, 2),
            usage(dayTwo, tiktok, 3),
            usage(dayThree, instagram, 4),
            usage(after, instagram, 100),
        )

        val summary = DashboardSummary.periodSummary(
            usage = usage,
            startInclusive = dayOne,
            endInclusive = dayThree,
            dayCount = 3,
        )

        assertEquals(9, summary.total)
        assertEquals(3.0, summary.average, 0.001)
    }

    @Test
    fun periodSummaryRataRataNolJikaDayCountNol() {
        val summary = DashboardSummary.periodSummary(
            usage = listOf(usage(dayOne, instagram, 5)),
            startInclusive = dayOne,
            endInclusive = dayOne,
            dayCount = 0,
        )

        assertEquals(5, summary.total)
        assertEquals(0.0, summary.average, 0.001)
    }

    @Test
    fun appDisplayNamesUntukAplikasiDikenalDanTidakDikenal() {
        assertEquals("Instagram", AppDisplayNames.of(instagram))
        assertEquals("YouTube", AppDisplayNames.of("com.google.android.youtube"))
        assertEquals("Facebook", AppDisplayNames.of("com.facebook.katana"))
        assertEquals("TikTok", AppDisplayNames.of(tiktok))
        assertEquals("com.example.unknown", AppDisplayNames.of("com.example.unknown"))
    }
}
