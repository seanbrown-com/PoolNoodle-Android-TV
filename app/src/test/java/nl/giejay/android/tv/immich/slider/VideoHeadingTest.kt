package nl.giejay.android.tv.immich.slider

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class VideoHeadingTest {
    @Test
    fun keepsFilenameBeforeRecordingDate() {
        val row = Json.decodeFromString<VideoHeading>(
            """{"id":"123","title":"First swim","name":"IMG_0420.MOV","date":"2019-07-04"}""",
        )
        assertEquals("First swim", row.title)
        assertEquals("(IMG_0420.MOV) 2019-07-04", row.subtitle)
    }
}
