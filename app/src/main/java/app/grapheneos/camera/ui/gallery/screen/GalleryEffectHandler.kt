package app.grapheneos.camera.ui.gallery.screen

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.core.net.toUri
import app.grapheneos.camera.R
import app.grapheneos.camera.data.media.model.GeoCoordinates
import app.grapheneos.camera.ui.gallery.screen.model.GalleryMessage
import app.grapheneos.camera.ui.gallery.screen.model.GalleryScreenEffect as Effect
import app.grapheneos.camera.ui.mediaactions.CapturedItemIntents
import app.grapheneos.camera.ui.mediaactions.SystemGalleryLauncher

@Composable
internal fun rememberGalleryEffectHandler(
    systemGalleryLauncher: SystemGalleryLauncher,
    capturedItemIntents: CapturedItemIntents,
    onShowMessage: (GalleryMessage) -> Unit,
): GalleryEffectHandler {
    val currentOnShowMessage by rememberUpdatedState(onShowMessage)
    val activity = requireNotNull(LocalActivity.current) {
        "The gallery needs a hosting activity"
    }

    return remember(activity, systemGalleryLauncher, capturedItemIntents) {
        GalleryEffectHandlerImpl(
            activity = activity,
            systemGalleryLauncher = systemGalleryLauncher,
            capturedItemIntents = capturedItemIntents,
            showMessage = { message -> currentOnShowMessage(message) },
        )
    }
}

internal interface GalleryEffectHandler {
    fun handle(effect: Effect)
}

internal class GalleryEffectHandlerImpl(
    private val activity: Activity,
    private val systemGalleryLauncher: SystemGalleryLauncher,
    private val capturedItemIntents: CapturedItemIntents,
    private val showMessage: (GalleryMessage) -> Unit,
) : GalleryEffectHandler {

    override fun handle(effect: Effect) {
        when (effect) {
            is Effect.Edit -> edit(effect)
            is Effect.Share -> share(effect)
            is Effect.UseAs -> useAs(effect)
            is Effect.OpenMap -> openMap(effect.location)
            is Effect.OpenSystemGallery -> systemGalleryLauncher.open(activity)
            is Effect.ShowInSystemGallery -> systemGalleryLauncher.openItem(
                activity = activity,
                item = effect.item,
            )

            is Effect.TextCopied -> showText(R.string.copied_text_to_clipboard)
            is Effect.ItemDeleted -> showText(R.string.deleted_successfully)
            is Effect.DeletionFailed -> showText(R.string.deleting_unexpected_error)
            is Effect.RestoreFailed -> showText(R.string.restoring_unexpected_error)
        }
    }

    private fun edit(effect: Effect.Edit) {
        val error = capturedItemIntents.edit(
            activity = activity,
            item = effect.item,
            useDefaultEditor = effect.usesDefaultEditor,
        )

        error?.let(::showText)
    }

    private fun share(effect: Effect.Share) {
        val error = capturedItemIntents.share(
            activity = activity,
            item = effect.item,
        )

        error?.let(::showText)
    }

    private fun useAs(effect: Effect.UseAs) {
        val error = capturedItemIntents.useAs(
            activity = activity,
            item = effect.item,
        )

        error?.let(::showText)
    }

    private fun openMap(location: GeoCoordinates) {
        val coordinates = "${location.latitude},${location.longitude}"
        val intent = Intent(Intent.ACTION_VIEW, "geo:$coordinates?q=$coordinates".toUri())
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)

        try {
            activity.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            showText(R.string.gallery_details_no_map_app)
        }
    }

    private fun showText(@StringRes text: Int) {
        showMessage(GalleryMessage(text))
    }
}
