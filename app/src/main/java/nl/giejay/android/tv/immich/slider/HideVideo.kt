package nl.giejay.android.tv.immich.slider

import android.app.AlertDialog
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import nl.giejay.android.tv.immich.R
import nl.giejay.android.tv.immich.api.ApiClient
import kotlin.coroutines.resume

/** Keep playback paused while confirming, and leave the current screen intact on failure. */
internal class HideVideo(
    private val fragment: Fragment,
    private val api: ApiClient,
    private val onHidden: (String) -> Unit,
) {
    fun confirm(id: String, resume: () -> Unit) {
        fragment.viewLifecycleOwner.lifecycleScope.launch {
            if (!ask()) {
                resume()
                return@launch
            }
            api.archiveVideo(id).fold(
                ifLeft = {
                    Toast.makeText(fragment.requireContext(), R.string.hide_video_failed, Toast.LENGTH_LONG).show()
                    resume()
                },
                ifRight = {
                    onHidden(id)
                    fragment.findNavController().popBackStack()
                },
            )
        }
    }

    private suspend fun ask(): Boolean = suspendCancellableCoroutine { continuation ->
        val dialog = AlertDialog.Builder(fragment.requireContext())
            .setTitle(R.string.hide_video_title)
            .setMessage(R.string.hide_video_message)
            .setNegativeButton(android.R.string.cancel) { _, _ -> continuation.resume(false) }
            .setPositiveButton(R.string.hide_video_confirm) { _, _ -> continuation.resume(true) }
            .setOnCancelListener { continuation.resume(false) }
            .show()
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).requestFocus()
        continuation.invokeOnCancellation { dialog.dismiss() }
    }
}
