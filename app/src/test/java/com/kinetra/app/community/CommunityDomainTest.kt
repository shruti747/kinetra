package com.kinetra.app.community

import com.kinetra.app.community.model.*
import org.junit.Assert.*
import org.junit.Test

class CommunityDomainTest {

    @Test
    fun clubCategory_mappingAndCreatableExcludesAll() {
        assertEquals(7, ClubCategory.creatableCategories.size)
        assertFalse(ClubCategory.creatableCategories.contains(ClubCategory.ALL))
        assertEquals(ClubCategory.COLLEGE_SPORTS, ClubCategory.fromApi("College Sports"))
        assertEquals(ClubCategory.CYCLING, ClubCategory.fromApi("cycling"))
        assertEquals(ClubCategory.RUNNING, ClubCategory.fromApi("unknown_category"))
    }

    @Test
    fun clubDto_roleAndVisibilityHelpers() {
        val adminClub = ClubDto(
            id = 1,
            name = "Campus Track",
            description = "Sprint & distance",
            category = "College Sports",
            visibility = "private",
            membership_status = "admin"
        )
        assertTrue(adminClub.isAdmin)
        assertTrue(adminClub.isModeratorOrAdmin)
        assertTrue(adminClub.isMember)
        assertFalse(adminClub.isPending)
        assertTrue(adminClub.isPrivate)

        val pendingClub = adminClub.copy(membership_status = "pending")
        assertFalse(pendingClub.isMember)
        assertTrue(pendingClub.isPending)
        assertFalse(pendingClub.isAdmin)
    }

    @Test
    fun shareVisibility_enforcesStrictPrivacyRules() {
        val viewerId = 10
        val authorId = 20

        // Owner always sees their own post
        assertTrue(CommunityFormatters.isShareAllowedForViewer("private", authorId, authorId, false, emptySet(), null))

        // Private never visible to other users
        assertFalse(CommunityFormatters.isShareAllowedForViewer("private", authorId, viewerId, true, setOf(1, 2), 1))

        // Friends visible only when following
        assertFalse(CommunityFormatters.isShareAllowedForViewer("friends", authorId, viewerId, false, emptySet(), null))
        assertTrue(CommunityFormatters.isShareAllowedForViewer("friends", authorId, viewerId, true, emptySet(), null))

        // Club visible only to club members
        assertFalse(CommunityFormatters.isShareAllowedForViewer("club", authorId, viewerId, true, setOf(2), 1))
        assertTrue(CommunityFormatters.isShareAllowedForViewer("club", authorId, viewerId, false, setOf(1, 2), 1))

        // Public visible to all
        assertTrue(CommunityFormatters.isShareAllowedForViewer("public", authorId, viewerId, false, emptySet(), null))
    }

    @Test
    fun challengeDto_progressFractionClamped() {
        val ch = ChallengeDto(
            id = 1,
            title = "Run 25K",
            description = "Monthly distance",
            sport_category = "Running",
            challenge_type = "individual",
            goal_metric = "distance_km",
            target_value = 25.0,
            start_date = "2026-12-01 00:00:00",
            end_date = "2026-12-31 23:59:59",
            my_progress = 12.5
        )
        assertEquals(0.5f, ch.progressFraction, 0.001f)

        val overCompleted = ch.copy(my_progress = 40.0)
        assertEquals(1.0f, overCompleted.progressFraction, 0.001f)
    }

    @Test
    fun formatters_activityMetricsAndRankDelta() {
        assertEquals("5:30", CommunityFormatters.formatDurationSeconds(330))
        assertEquals("1h 05m", CommunityFormatters.formatDurationSeconds(3900))
        assertEquals("10.50 km", CommunityFormatters.formatDistanceKm(10.5))

        // Cycling shows km/h; running shows pace
        assertEquals(
            "25.0 km/h",
            CommunityFormatters.formatPrimaryActivityMetric("cycling", 25.0, 3600, null, 25.0)
        )
        assertEquals(
            "5'00\" /km",
            CommunityFormatters.formatPrimaryActivityMetric("running", 5.0, 1500, "5'00\" /km", 12.0)
        )

        assertEquals("NEW", CommunityFormatters.formatRankChangeLabel(null))
        assertEquals("+3", CommunityFormatters.formatRankChangeLabel(3))
        assertEquals("-2", CommunityFormatters.formatRankChangeLabel(-2))
        assertEquals("-", CommunityFormatters.formatRankChangeLabel(0))
    }

    @Test
    fun sanitizeComment_trimsAndCapsLength() {
        val raw = "   Great pace today!   "
        assertEquals("Great pace today!", CommunityFormatters.sanitizeClientComment(raw))

        val huge = "a".repeat(600)
        assertEquals(500, CommunityFormatters.sanitizeClientComment(huge).length)
    }
}
