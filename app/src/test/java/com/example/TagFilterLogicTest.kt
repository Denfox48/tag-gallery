package com.example

import com.example.data.local.entity.MediaEntity
import com.example.data.local.entity.MediaItemWithTags
import com.example.data.local.entity.TagEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TagFilterLogicTest {

    private val tagNature = TagEntity(id = 1, name = "Природа", colorHex = "#10B981")
    private val tagMountains = TagEntity(id = 2, name = "Горы", colorHex = "#3B82F6")
    private val tagWinter = TagEntity(id = 3, name = "Зима", colorHex = "#06B6D4")
    private val tagDraft = TagEntity(id = 4, name = "Черновик", colorHex = "#6B7280")

    private val item1 = MediaItemWithTags(
        media = MediaEntity(id = 1, folderId = 1, uriString = "uri1", displayName = "Горы_лето.jpg", mimeType = "image/jpeg"),
        tags = listOf(tagNature, tagMountains)
    )

    private val item2 = MediaItemWithTags(
        media = MediaEntity(id = 2, folderId = 1, uriString = "uri2", displayName = "Горы_зима.jpg", mimeType = "image/jpeg"),
        tags = listOf(tagNature, tagMountains, tagWinter)
    )

    private val item3 = MediaItemWithTags(
        media = MediaEntity(id = 3, folderId = 1, uriString = "uri3", displayName = "Эскиз.jpg", mimeType = "image/jpeg"),
        tags = listOf(tagDraft)
    )

    @Test
    fun testIncludeAndExcludeTagFilter() {
        val allItems = listOf(item1, item2, item3)

        // Filter: +Горы (Must have Mountains) AND -Зима (Must NOT have Winter)
        val includedTagIds = setOf(tagMountains.id)
        val excludedTagIds = setOf(tagWinter.id)

        val filtered = allItems.filter { item ->
            val itemTagIds = item.tags.map { it.id }.toSet()
            val matchesIncluded = includedTagIds.isEmpty() || itemTagIds.containsAll(includedTagIds)
            val matchesExcluded = excludedTagIds.isEmpty() || !itemTagIds.any { excludedTagIds.contains(it) }
            matchesIncluded && matchesExcluded
        }

        // item1 has Mountains and no Winter -> Match
        // item2 has Mountains but HAS Winter -> Excluded!
        // item3 doesn't have Mountains -> Excluded!
        assertEquals(1, filtered.size)
        assertEquals(1L, filtered[0].media.id)
        assertEquals("Горы_лето.jpg", filtered[0].media.displayName)
    }

    @Test
    fun testExcludeDraftFilter() {
        val allItems = listOf(item1, item2, item3)

        // Filter: -Черновик
        val excludedTagIds = setOf(tagDraft.id)

        val filtered = allItems.filter { item ->
            val itemTagIds = item.tags.map { it.id }.toSet()
            !itemTagIds.any { excludedTagIds.contains(it) }
        }

        assertEquals(2, filtered.size)
        assertFalse(filtered.any { it.media.id == 3L })
    }
}
