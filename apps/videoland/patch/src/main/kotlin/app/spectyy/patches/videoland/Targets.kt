package app.spectyy.patches.videoland

import app.reseam.patch.Type
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.fieldTarget
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods

/** Videoland for phones/tablets and for Android TV share this package name. */
internal const val VIDEOLAND = "nl.rtl.videoland.v2"

private const val BEDROCK = "com.bedrockstreaming"

// Bedrock keeps its feature class names; R8 renames their methods per build and per
// form factor (the ad-loader flag is d() on TV, e() on phones). Targets therefore name
// the class and describe the method by shape or by the strings it loads.

/** `playerAdsLoaderEnabled` remote-config getter on PlayerConfigImpl. */
internal val adsLoaderEnabled = method("adsLoaderEnabled") {
    strings("playerAdsLoaderEnabled")
    returns(Type.Boolean)
    params()
}

/** Builds the ad handler for the queue path. Callers treat null as "no ads for this media". */
internal val createAdHandler = method("createAdHandler") {
    inClass(klass("$BEDROCK.feature.player.domain.mediaplayer.usecase.CreateAdHandlerUseCase"))
    paramCount(3)
    param(0, Type.Context)
    param(1, "$BEDROCK.component.layout.domain.core.model.MediaItem")
}

private val adEngineRequester = klass("$BEDROCK.feature.adengine.domain.requester.AdEngineAdRequester")
private val lBannerRequester = klass("$BEDROCK.feature.adengine.domain.lbanner.LBannerAdRequester")

/** Suspend functions of the VMAP requester: cue points, and the ad items for one break. */
internal val adEngineRequests = methods("adEngineRequests") {
    inClass(adEngineRequester)
    returns("java.lang.Object")
}

/** L-banner (non-linear overlay) requester: cue points list, then one nullable ad item. */
internal val lBannerCuePoints = method("lBannerCuePoints") {
    inClass(lBannerRequester)
    returns("java.lang.Object")
    paramCount(1)
}
internal val lBannerItem = method("lBannerItem") {
    inClass(lBannerRequester)
    returns("java.lang.Object")
    paramCount(2)
    param(0, Type.Long)
}

/** Optional VAST pause-ad configuration on AdEngineConfigImpl (the class's one getter). */
internal val pauseAdConfig = method("pauseAdConfig") {
    inClass(klass("$BEDROCK.feature.adengine.data.config.AdEngineConfigImpl"))
    params()
}

/**
 * Replay control's pause hook (TvReplayControl / MobileReplayControl). It schedules the
 * legacy pause-ad overlay and starts the PauseAdCoordinator; nothing else.
 */
internal val onPauseShowAd = method("onPauseShowAd") {
    strings("playerPauseAdEnabled", "playerAdPauseDelay")
    returns(Type.Void)
    params()
}

/** Builds the Yospace DAI (server-stitched ads) resource for live; null makes live use its fallback stream. */
internal val yospaceDaiResource = method("yospaceDaiResource") {
    inClass(klass("$BEDROCK.plugin.yospace.YospaceDaiResourceCreator"))
    paramCount(1)
}

// Tracking

/** Remote-config boolean lookup, ConfigImpl.h(String). */
internal val configBoolean = method("configBoolean") {
    inClass(klass("$BEDROCK.component.config.domain.ConfigImpl"))
    params(Type.String)
    returns(Type.Boolean)
}

private const val TEALIUM = "$BEDROCK.plugin.tealium.TealiumTaggingPlan"

/**
 * TealiumTaggingPlan's static dispatch helper: every event and page view reaches the Tealium
 * SDK through it (queued until the SDK is ready, then handed over). The public track methods
 * differ per build; this one is `static void (TealiumTaggingPlan, Dispatch)` on both.
 */
internal val tealiumDispatch = method("tealiumDispatch") {
    inClass(klass(TEALIUM))
    flags(AccessFlags.STATIC)
    returns(Type.Void)
    paramCount(2)
    param(0, TEALIUM)
}

internal const val SNOWPLOW_TRACKER = "$BEDROCK.plugin.snowplow.SnowplowTracker"
internal const val SNOWPLOW_MAPPER = "Lcom/bedrockstreaming/plugin/snowplow/SnowplowEntityMapper;"
internal val snowplowInit = method("snowplowInit") {
    inClass(klass(SNOWPLOW_TRACKER))
    name("<init>")
    hasParam("$BEDROCK.plugin.snowplow.SnowplowEntityMapper")
}

internal val googleAdvertisingId = method("googleAdvertisingId") {
    inClass(klass("$BEDROCK.plugin.advertisingid.google.data.GoogleAdvertisingIdSource"))
    params()
}

/** The "no advertising ID" singleton the source returns when Play services has none: `sget-object` then `return-object`. */
internal val noAdvertisingId = fieldTarget("noAdvertisingId") {
    val insns = googleAdvertisingId.method.instructions
    insns.indices.firstNotNullOfOrNull { i ->
        insns[i].fieldRef?.takeIf {
            insns[i].opcode == Opcode.SGET_OBJECT && insns.getOrNull(i + 1)?.opcode == Opcode.RETURN_OBJECT
        }
    } ?: error("Could not find the advertising-ID unavailable result")
}

internal val newRelicStart = klass("com.newrelic.agent.android.NewRelic").method("start") {
    params(Type.Context)
}

/** Firebase datatransport CCT backend: sends the queued analytics/log batch over HTTP. */
internal val cctSend = method("cctSend") {
    strings("Making request to: %s")
}

// Phone-only SDKs. Absent on Android TV, so these are matched as lists that may be empty.

/** Salesforce Marketing Cloud analytics switches (push, inbox and account services stay). */
internal val salesforceAnalyticsEnable = methods("salesforceAnalyticsEnable") {
    custom { owner.startsWith("Lcom/salesforce/marketingcloud/analytics/") && instructionCount > 0 &&
        (name == "enableAnalytics" || name == "enablePiAnalytics") && proto == "()V" }
}
internal val salesforceAnalyticsEnabled = methods("salesforceAnalyticsEnabled") {
    custom { owner.startsWith("Lcom/salesforce/marketingcloud/analytics/") && instructionCount > 0 &&
        (name == "areAnalyticsEnabled" || name == "arePiAnalyticsEnabled") && proto == "()Z" }
}

/** Usabilla feedback SDK event and Bedrock's Usabilla tagging plan. */
internal val usabillaSendEvent = methods("usabillaSendEvent") {
    custom { owner == "Lcom/usabilla/sdk/ubform/Usabilla;" && name == "sendEvent" && instructionCount > 0 &&
        proto == "(Landroid/content/Context;Ljava/lang/String;)V" }
}
internal val usabillaTaggingEvent = methods("usabillaTaggingEvent") {
    custom { owner == "Lcom/bedrockstreaming/plugin/usabilla/UsabillaTaggingPlan;" && instructionCount > 0 &&
        proto == "(Ljava/lang/String;Ljava/util/Map;)V" }
}
