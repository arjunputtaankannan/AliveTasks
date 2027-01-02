package com.example.alivetasks.data.updates

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class AppUpdatesTest {
    private fun release(name: String = "AliveTasks-10.apk") = JSONObject(
        """{"tag_name":"v1.10","assets":[{"name":"$name","state":"uploaded","size":12000}]}"""
    )

    @Test fun comparesNumericBuildCodes() {
        assertEquals(UpdateResult.Available(10), githubUpdate(release(), 9))
        assertEquals(UpdateResult.Current, githubUpdate(release(), 10))
        assertEquals(UpdateResult.Current, githubUpdate(release(), 11))
    }

    @Test fun ignoresUnpublishedAndUnusableReleases() {
        for (flag in listOf("draft", "prerelease")) {
            assertEquals(UpdateResult.NoRelease, githubUpdate(release().put(flag, true), 1))
        }
        for (name in listOf("debug.apk", "AliveTasks-10.aab", "AliveTasks-10.apk.zip", "AliveTasks-999999999999.apk")) {
            assertEquals(UpdateResult.NoRelease, githubUpdate(release(name), 1))
        }
        val partial = release()
        partial.getJSONArray("assets").getJSONObject(0).put("state", "starter")
        assertEquals(UpdateResult.NoRelease, githubUpdate(partial, 1))
        assertEquals(UpdateResult.Unavailable, githubUpdate(JSONObject(), 1))
    }
}
