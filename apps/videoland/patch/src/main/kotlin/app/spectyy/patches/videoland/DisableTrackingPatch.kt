// Ported from the Morphe "Disable tracking" patches for Videoland (Android and Android TV) by
// Dutch App Patches (https://gitlab.com/johninnld/nl-morphe-patches), GPL-3.0-or-later.

package app.spectyy.patches.videoland

import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.point
import app.reseam.patch.replace
import app.reseam.patch.patch

/** Remote-config switches read through ConfigImpl.h(String); forced to false where they are read. */
private val TRACKING_KEYS = listOf("activateTealium", "playerNPAWv7Enabled", "playerSnowplowMediaTrackingEnabled")

private val MEASUREMENT_FLAGS = mapOf(
    "firebase_analytics_collection_deactivated" to true,
    "firebase_analytics_collection_enabled" to false,
    "google_analytics_adid_collection_enabled" to false,
    "firebase_crashlytics_collection_enabled" to false,
    "firebase_performance_collection_deactivated" to true,
    "firebase_sessions_enabled" to false,
    "delivery_metrics_exported_to_big_query_enabled" to false,
    "com.facebook.sdk.AutoLogAppEventsEnabled" to false,
    "com.facebook.sdk.AdvertiserIDCollectionEnabled" to false,
)

private val AD_PERMISSIONS = setOf(
    "com.google.android.gms.permission.AD_ID",
    "android.permission.ACCESS_ADSERVICES_AD_ID",
    "android.permission.ACCESS_ADSERVICES_ATTRIBUTION",
    "android.permission.ACCESS_ADSERVICES_TOPICS",
    "android.permission.ACCESS_ADSERVICES_CUSTOM_AUDIENCE",
)

private const val NEW_RELIC_PROVIDER = "com.newrelic.agent.android.rum.contentprovider.NewRelicAppContentProvider"

val disableTracking = patch(VideolandPatchStrings.disableTracking) {
    description(VideolandPatchStrings.disableTrackingDescription)
    compatibleWith(VIDEOLAND)

    execute {
        // Checked on every read, so cached and remotely refreshed values are covered.
        // Every other key keeps its own value.
        configBoolean.before {
            for (key in TRACKING_KEYS) {
                val matches = callStatic(
                    "java.util.Objects", "equals", "(Ljava/lang/Object;Ljava/lang/Object;)Z",
                    string(key), param(0),
                )
                whenTrue(matches) { returnFalse() }
            }
        }

        tealiumDispatch.alwaysReturn()

        salesforceAnalyticsEnable.forEach { alwaysReturn() }
        salesforceAnalyticsEnabled.forEach { alwaysReturn(false) }
        usabillaSendEvent.forEach { alwaysReturn() }
        usabillaTaggingEvent.forEach { alwaysReturn() }

        // The constructor builds an emitter and sends an init event before any feature
        // flag is read. Return once the entity mapper is stored: the tracker and session
        // fields stay null, which its callers already handle.
        snowplowInit.point { field { owner("L${SNOWPLOW_TRACKER.replace('.', '/')};"); type(SNOWPLOW_MAPPER) } }
            .after { returnVoid() }

        googleAdvertisingId.replace { returnValue(staticField(noAdvertisingId)) }
        newRelicStart.alwaysReturn()

        // Firebase datatransport upload: answer as HTTP 403, which the uploader treats as
        // fatal for the batch. It drops the batch without a network call or a retry.
        val uploadResult = cctSend.method.returnType
        cctSend.replace {
            returnValue(newInstance(uploadResult, "(ILjava/net/URL;J)V", int(403), nullObject, long(0)))
        }

        manifest.edit {
            val application = findByTag("application").single()
            for ((name, value) in MEASUREMENT_FLAGS) {
                val existing = application.children.filter { it.tag == "meta-data" && it["android:name"] == name }
                check(existing.size <= 1) { "Duplicate measurement flag $name" }
                val node = existing.singleOrNull() ?: createElement("meta-data").also { application.appendChild(it) }
                node["android:name"] = name
                node["android:value"] = value.toString()
            }
            findByTag("uses-permission").filter { it["android:name"] in AD_PERMISSIONS }.forEach { it.remove() }
            findByTag("provider").filter { it["android:name"] == NEW_RELIC_PROVIDER }.forEach { it.remove() }
        }

        log.info("Tealium, Snowplow, NPAW, advertising ID, New Relic and Firebase/Facebook measurement disabled")
    }
}
