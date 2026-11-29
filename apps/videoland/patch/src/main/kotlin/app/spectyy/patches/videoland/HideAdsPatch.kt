// Ported from the Morphe "Hide ads" patches for Videoland (Android and Android TV) by
// Dutch App Patches (https://gitlab.com/johninnld/nl-morphe-patches), GPL-3.0-or-later.

package app.spectyy.patches.videoland

import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.point
import app.reseam.patch.replace
import app.reseam.patch.alwaysReturnNull
import app.reseam.patch.patch

private const val EMPTY_LIST = "()Ljava/util/List;"

val hideAds = patch(VideolandPatchStrings.hideAds) {
    description(VideolandPatchStrings.hideAdsDescription)
    compatibleWith(VIDEOLAND)

    execute {
        // Keep the optional ExoPlayer AdsLoader path off, whatever remote config says.
        // Queue items then hand the player no ad Bag, so no ad tag reaches Media3.
        adsLoaderEnabled.alwaysReturn(false)
        // The queue path's handler factory: null means "this media has no ads".
        createAdHandler.alwaysReturnNull()

        // Both paths read VMAP cue points and break items through these suspend functions.
        // Complete at once with an empty list, so callers resume normally.
        adEngineRequests.forEach {
            replace { returnValue(callStatic("java.util.Collections", "emptyList", EMPTY_LIST)) }
        }
        // L-banner overlays: no cue points, and a null item for any one of them.
        lBannerCuePoints.replace { returnValue(callStatic("java.util.Collections", "emptyList", EMPTY_LIST)) }
        lBannerItem.alwaysReturnNull()

        // Pause ads: no VAST pause-ad configuration, and the replay control's pause hook,
        // which only schedules the legacy overlay and the pause-ad coordinator, does nothing.
        pauseAdConfig.alwaysReturnNull()
        onPauseShowAd.alwaysReturn()

        // Live: without a Yospace DAI resource, LiveQueueItem plays its fallback stream.
        // A DAI-only channel may still carry server-stitched ads.
        yospaceDaiResource.alwaysReturnNull()

        log.info("Ad engine requests, pause ads, L-banners and Yospace DAI disabled")
    }
}
