package nl.giejay.android.tv.immich

import android.content.ComponentName
import android.content.Context
import android.graphics.Color
import androidx.core.graphics.drawable.toBitmap
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "xhdpi")
class TvBannerTest {
    @Test
    fun launcherAndApplicationProvideBothSquareAndWideArtwork() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val app = context.applicationInfo
        val launcher = context.packageManager.getActivityInfo(ComponentName(context, MainActivity::class.java), 0)
        assertThat(app.banner).isEqualTo(R.drawable.pool_banner)
        assertThat(app.icon).isEqualTo(R.drawable.pool_icon)
        assertThat(launcher.icon).isEqualTo(app.icon)
        assertThat(launcher.banner).isEqualTo(app.banner)
    }

    @Test
    fun launcherShowsTheNoodleLeftOfTheWordmarkOnLightBlue() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val artwork = requireNotNull(context.getDrawable(R.drawable.pool_banner))
        assertThat(artwork.intrinsicWidth).isEqualTo(1280)
        assertThat(artwork.intrinsicHeight).isEqualTo(720)
        val banner = artwork.toBitmap(320, 180)
        assertThat(banner.width).isEqualTo(320)
        assertThat(banner.height).isEqualTo(180)

        val blue = Color.rgb(145, 206, 248)
        for (x in 0 until banner.width) {
            assertThat(banner.getPixel(x, 0)).isEqualTo(blue)
            assertThat(banner.getPixel(x, banner.height - 1)).isEqualTo(blue)
        }

        val middle = banner.height / 2
        val left = (0 until 100).map { banner.getPixel(it, middle) }
        assertThat(left.any { Color.red(it) > 200 && Color.blue(it) < 100 }).isTrue()
        val ink = Color.rgb(11, 41, 72)
        assertThat((100 until 200).map { banner.getPixel(it, middle) }).contains(ink)
        assertThat((200 until 310).map { banner.getPixel(it, middle) }).contains(ink)
    }

    @Test
    fun squareLauncherUsesTheFullBlueSurfaceAndKeepsBothSidesOfTheBrand() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val icon = requireNotNull(context.getDrawable(R.drawable.pool_icon))
        // Some Fire launchers extract a bitmap without inflating XML layers.
        assertThat(icon).isInstanceOf(android.graphics.drawable.BitmapDrawable::class.java)
        assertThat(icon.intrinsicWidth).isEqualTo(512)
        assertThat(icon.intrinsicHeight).isEqualTo(512)
        val blue = Color.rgb(145, 206, 248)
        for (size in listOf(96, 192, 320)) {
            val square = icon.toBitmap(size, size)
            for (i in 0 until size) {
                assertThat(square.getPixel(i, 0)).isEqualTo(blue)
                assertThat(square.getPixel(i, size - 1)).isEqualTo(blue)
                assertThat(square.getPixel(0, i)).isEqualTo(blue)
                assertThat(square.getPixel(size - 1, i)).isEqualTo(blue)
            }
            val row = (0 until size).map { square.getPixel(it, size / 2) }
            assertThat(row.take(size / 3).any { Color.red(it) > 200 && Color.blue(it) < 100 }).isTrue()
            assertThat(row.takeLast(size / 4).any { Color.red(it) < 60 && Color.green(it) < 95 }).isTrue()
        }
    }
}
