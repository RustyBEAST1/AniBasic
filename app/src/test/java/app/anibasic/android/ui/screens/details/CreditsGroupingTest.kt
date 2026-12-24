package app.anibasic.android.ui.screens.details

import app.anibasic.android.domain.model.StaffCredit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CreditsGroupingTest {

    @Test
    fun `staff credits group by trimmed case-insensitive name in catalog order`() {
        val staff = listOf(
            StaffCredit(name = "Kanehito Yamada", role = "Original Creator"),
            StaffCredit(name = "  kanehito yamada ", role = "Series Composition"),
            StaffCredit(name = "Evan Call", role = "Music"),
            StaffCredit(name = "Kanehito Yamada", role = "Script"),
            StaffCredit(name = "", role = "Ignored"),
            StaffCredit(name = "   ", role = "Ignored too"),
        )

        val grouped = groupStaffCredits(staff)

        assertEquals(2, grouped.size)
        assertEquals(
            listOf("Original Creator", "Series Composition", "Script"),
            grouped[0].map { it.role },
        )
        assertEquals("Kanehito Yamada", grouped[0][0].name)
        assertEquals(listOf("Music"), grouped[1].map { it.role })
    }

    @Test
    fun `featured staff prefers original creator first and keeps catalog order for the rest`() {
        val staff = listOf(
            StaffCredit(name = "Director A", role = "Director"),
            StaffCredit(name = "Composer B", role = "Music"),
            StaffCredit(name = "Creator C", role = "Original Story"),
            StaffCredit(name = "Writer D", role = "Series Composition"),
        )
        val groups = groupStaffCredits(staff)

        val split = splitFeaturedStaff(groups, count = 2)

        assertEquals(2, split.featured.size)
        assertEquals("Creator C", split.featured[0].first().name)
        assertEquals("Director A", split.featured[1].first().name)
        assertEquals(
            listOf("Composer B", "Writer D"),
            split.remaining.map { it.first().name },
        )
    }

    @Test
    fun `featured staff handles empty lists, single people and zero count without inventing entries`() {
        assertTrue(splitFeaturedStaff(emptyList()).featured.isEmpty())
        assertTrue(splitFeaturedStaff(emptyList()).remaining.isEmpty())

        val one = groupStaffCredits(listOf(StaffCredit(name = "Solo", role = "Director")))
        val single = splitFeaturedStaff(one, count = 2)
        assertEquals(1, single.featured.size)
        assertEquals("Solo", single.featured.first().first().name)
        assertTrue(single.remaining.isEmpty())

        val zero = splitFeaturedStaff(one, count = 0)
        assertTrue(zero.featured.isEmpty())
        assertEquals(one, zero.remaining)

        val noOriginal = groupStaffCredits(
            listOf(
                StaffCredit(name = "First", role = "Director"),
                StaffCredit(name = "Second", role = "Music"),
                StaffCredit(name = "Third", role = "Editing"),
            ),
        )
        val fallback = splitFeaturedStaff(noOriginal, count = 2)
        assertEquals(listOf("First", "Second"), fallback.featured.map { it.first().name })
        assertEquals(listOf("Third"), fallback.remaining.map { it.first().name })
    }

    @Test
    fun `initials use two letters for single words and first plus last for full names`() {
        assertEquals("KY", creditsInitials("Kanehito Yamada"))
        assertEquals("KY", creditsInitials("  kanehito   yamada  "))
        assertEquals("MC", creditsInitials("MADHOUSE"))
        assertEquals("MC", creditsInitials("Madhouse"))
        assertEquals("?", creditsInitials(""))
        assertEquals("?", creditsInitials("   "))
        assertEquals("AB", creditsInitials("A B C"))
    }

    @Test
    fun `original creator detection matches real roles only`() {
        assertTrue(isOriginalOrCreatorRole("Original Creator"))
        assertTrue(isOriginalOrCreatorRole("Original Story"))
        assertTrue(isOriginalOrCreatorRole("creator"))
        assertTrue(isOriginalOrCreatorRole("STORY"))
        assertFalse(isOriginalOrCreatorRole("Director"))
        assertFalse(isOriginalOrCreatorRole("Animation Director"))
        assertFalse(isOriginalOrCreatorRole("Music"))
    }
}
