package com.matthew.sportiliapp.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateNoticeTest {
    @Test fun recommendsNewerBuild() = assertTrue(UpdateNotice.shouldRecommend(36, 37, 0))
    @Test fun silentWhenUpToDate() = assertFalse(UpdateNotice.shouldRecommend(37, 37, 0))
    @Test fun silentWhenInstalledIsNewer() = assertFalse(UpdateNotice.shouldRecommend(38, 37, 0))
    @Test fun silentWithoutRemoteValue() = assertFalse(UpdateNotice.shouldRecommend(36, null, 0))
    @Test fun silentAfterPostponingThatBuild() = assertFalse(UpdateNotice.shouldRecommend(36, 37, 37))
    @Test fun asksAgainForALaterBuild() = assertTrue(UpdateNotice.shouldRecommend(36, 38, 37))

    @Test fun parsesNumbersAndStrings() {
        assertEquals(37L, UpdateNotice.parseLatest(37L))
        assertEquals(37L, UpdateNotice.parseLatest(37.0))
        assertEquals(37L, UpdateNotice.parseLatest(" 37 "))
        assertNull(UpdateNotice.parseLatest("x"))
        assertNull(UpdateNotice.parseLatest(0))
        assertNull(UpdateNotice.parseLatest(null))
    }
}
