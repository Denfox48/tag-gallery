package com.example.data.scanner

import com.example.data.local.dao.GalleryDao
import com.example.data.local.entity.FolderEntity
import com.example.data.local.entity.MediaEntity
import com.example.data.local.entity.MediaTagCrossRef
import com.example.data.local.entity.TagEntity

object SampleDataGenerator {

    val INITIAL_TAGS = listOf(
        TagEntity(id = 1, name = "Природа", colorHex = "#10B981"),      // Emerald green
        TagEntity(id = 2, name = "Горы", colorHex = "#3B82F6"),         // Blue
        TagEntity(id = 3, name = "Море", colorHex = "#06B6D4"),         // Cyan
        TagEntity(id = 4, name = "Город", colorHex = "#8B5CF6"),        // Purple
        TagEntity(id = 5, name = "Закат", colorHex = "#F59E0B"),        // Amber
        TagEntity(id = 6, name = "Избранное", colorHex = "#EF4444"),    // Red
        TagEntity(id = 7, name = "Архитектура", colorHex = "#EC4899"),  // Pink
        TagEntity(id = 8, name = "Черновик", colorHex = "#6B7280"),     // Grey
        TagEntity(id = 9, name = "Семья", colorHex = "#14B8A6"),        // Teal
        TagEntity(id = 10, name = "Лес", colorHex = "#059669")          // Dark green
    )

    suspend fun seedSampleDataIfEmpty(dao: GalleryDao) {
        // Insert tags
        INITIAL_TAGS.forEach { tag ->
            dao.insertTag(tag)
        }

        // Check if folders already exist
        // Folder 1: "Путешествия 2024" (Travel 2024)
        val travelFolder = FolderEntity(
            uriString = "sample://folder/travel",
            displayName = "Путешествия 2024",
            isEnabled = true,
            isSample = true,
            itemCount = 6
        )
        val travelFolderId = dao.insertFolder(travelFolder)

        // Folder 2: "Природа и Пейзажи" (Nature & Landscapes)
        val natureFolder = FolderEntity(
            uriString = "sample://folder/nature",
            displayName = "Природа и Пейзажи",
            isEnabled = true,
            isSample = true,
            itemCount = 6
        )
        val natureFolderId = dao.insertFolder(natureFolder)

        // Folder 3: "Городская съемка" (Urban photos)
        val cityFolder = FolderEntity(
            uriString = "sample://folder/city",
            displayName = "Городская съемка",
            isEnabled = false, // Disabled initially to showcase "exclusive to selected folders" feature!
            isSample = true,
            itemCount = 4
        )
        val cityFolderId = dao.insertFolder(cityFolder)

        // Media items for Travel
        val travelPhotos = listOf(
            SampleMediaItem(
                name = "Горный_перевал_Альпы.jpg",
                url = "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?w=800&auto=format&fit=crop",
                tagNames = listOf("Горы", "Природа", "Избранное")
            ),
            SampleMediaItem(
                name = "Лазурная_бухта_закат.jpg",
                url = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=800&auto=format&fit=crop",
                tagNames = listOf("Море", "Закат", "Избранное")
            ),
            SampleMediaItem(
                name = "Старый_маяк_на_скале.jpg",
                url = "https://images.unsplash.com/photo-1506744038136-46273834b3fb?w=800&auto=format&fit=crop",
                tagNames = listOf("Море", "Архитектура", "Природа")
            ),
            SampleMediaItem(
                name = "Палаточный_лагерь_утро.jpg",
                url = "https://images.unsplash.com/photo-1510312305653-8ed496efae75?w=800&auto=format&fit=crop",
                tagNames = listOf("Горы", "Природа", "Семья")
            ),
            SampleMediaItem(
                name = "Размытый_кадр_билеты.jpg",
                url = "https://images.unsplash.com/photo-1488646953014-85cb44e25828?w=800&auto=format&fit=crop",
                tagNames = listOf("Черновик")
            ),
            SampleMediaItem(
                name = "Озеро_на_рассвете.jpg",
                url = "https://images.unsplash.com/photo-1439853949127-fa647821eea0?w=800&auto=format&fit=crop",
                tagNames = listOf("Природа", "Горы", "Закат")
            )
        )

        travelPhotos.forEach { photo ->
            val mediaId = dao.insertMedia(
                MediaEntity(
                    folderId = travelFolderId,
                    uriString = photo.url,
                    displayName = photo.name,
                    mimeType = "image/jpeg",
                    size = 2_450_000L,
                    isSample = true
                )
            )
            attachTagsByName(dao, mediaId, photo.tagNames)
        }
        dao.updateFolderItemCount(travelFolderId)

        // Media items for Nature
        val naturePhotos = listOf(
            SampleMediaItem(
                name = "Туманный_хвойный_лес.jpg",
                url = "https://images.unsplash.com/photo-1448375240586-882707db888b?w=800&auto=format&fit=crop",
                tagNames = listOf("Лес", "Природа")
            ),
            SampleMediaItem(
                name = "Снежные_вершины_Кавказа.jpg",
                url = "https://images.unsplash.com/photo-1486870591958-9b9d0d1dda99?w=800&auto=format&fit=crop",
                tagNames = listOf("Горы", "Природа", "Избранное")
            ),
            SampleMediaItem(
                name = "Золотой_лес_осень.jpg",
                url = "https://images.unsplash.com/photo-1507725914440-e1e434774828?w=800&auto=format&fit=crop",
                tagNames = listOf("Лес", "Природа", "Закат")
            ),
            SampleMediaItem(
                name = "Водопад_в_ущелье.jpg",
                url = "https://images.unsplash.com/photo-1432405972618-c60b0225b8f9?w=800&auto=format&fit=crop",
                tagNames = listOf("Природа", "Горы")
            ),
            SampleMediaItem(
                name = "Тестовый_снимок_трава.jpg",
                url = "https://images.unsplash.com/photo-1500534623283-312aade485b7?w=800&auto=format&fit=crop",
                tagNames = listOf("Черновик", "Природа")
            ),
            SampleMediaItem(
                name = "Лазурные_волны_океан.jpg",
                url = "https://images.unsplash.com/photo-1505118380757-91f5f5632de0?w=800&auto=format&fit=crop",
                tagNames = listOf("Море", "Природа", "Избранное")
            )
        )

        naturePhotos.forEach { photo ->
            val mediaId = dao.insertMedia(
                MediaEntity(
                    folderId = natureFolderId,
                    uriString = photo.url,
                    displayName = photo.name,
                    mimeType = "image/jpeg",
                    size = 3_120_000L,
                    isSample = true
                )
            )
            attachTagsByName(dao, mediaId, photo.tagNames)
        }
        dao.updateFolderItemCount(natureFolderId)

        // Media items for City folder
        val cityPhotos = listOf(
            SampleMediaItem(
                name = "Небоскребы_в_сумерках.jpg",
                url = "https://images.unsplash.com/photo-1477959858617-67f30bc75b82?w=800&auto=format&fit=crop",
                tagNames = listOf("Город", "Архитектура", "Закат")
            ),
            SampleMediaItem(
                name = "Старинный_европейский_мост.jpg",
                url = "https://images.unsplash.com/photo-1513635269975-59663e0ac1ad?w=800&auto=format&fit=crop",
                tagNames = listOf("Город", "Архитектура")
            ),
            SampleMediaItem(
                name = "Уютные_улицы_фонари.jpg",
                url = "https://images.unsplash.com/photo-1444723121867-7a241cacace9?w=800&auto=format&fit=crop",
                tagNames = listOf("Город", "Избранное")
            ),
            SampleMediaItem(
                name = "Стеклянный_фасад_черновик.jpg",
                url = "https://images.unsplash.com/photo-1486406146926-c627a92ad1ab?w=800&auto=format&fit=crop",
                tagNames = listOf("Архитектура", "Черновик")
            )
        )

        cityPhotos.forEach { photo ->
            val mediaId = dao.insertMedia(
                MediaEntity(
                    folderId = cityFolderId,
                    uriString = photo.url,
                    displayName = photo.name,
                    mimeType = "image/jpeg",
                    size = 1_980_000L,
                    isSample = true
                )
            )
            attachTagsByName(dao, mediaId, photo.tagNames)
        }
        dao.updateFolderItemCount(cityFolderId)
    }

    private suspend fun attachTagsByName(dao: GalleryDao, mediaId: Long, tagNames: List<String>) {
        tagNames.forEach { name ->
            val tag = INITIAL_TAGS.firstOrNull { it.name == name }
            if (tag != null) {
                dao.insertMediaTag(MediaTagCrossRef(mediaId = mediaId, tagId = tag.id))
            }
        }
    }

    data class SampleMediaItem(
        val name: String,
        val url: String,
        val tagNames: List<String>
    )
}
