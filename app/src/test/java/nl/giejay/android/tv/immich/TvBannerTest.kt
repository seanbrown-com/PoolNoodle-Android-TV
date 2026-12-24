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
    fun sideloadedFireTvAndLeanbackResolveTheSameWideArtwork() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val app = context.applicationInfo
        val launcher = context.packageManager.getActivityInfo(ComponentName(context, MainActivity::class.java), 0)
        assertThat(app.banner).isEqualTo(R.drawable.pool_banner)
        assertThat(app.icon).isEqualTo(app.banner)
        assertThat(launcher.icon).isEqualTo(app.banner)
        assertThat(launcher.banner).isEqualTo(app.banner)
    }

    @Test
    fun launcherShowsTheNoodleLeftOfTheWordmarkOnLightBlue() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val banner = requireNotNull(context.getDrawable(R.drawable.pool_banner)).toBitmap()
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
}
