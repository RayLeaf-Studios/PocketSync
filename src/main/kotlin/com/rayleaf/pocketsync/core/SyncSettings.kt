package com.rayleaf.pocketsync.core

import com.rayleaf.pocketsync.common.errors.EnvVarError
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Settings of the sync service.
 *
 * @property maxClockDrift How far ahead of the server's time a timestamp sent by a device may be.
 * @property tombstoneRetention How long a deleted item is kept after it last changed on the server.
 * @property apiToken If set, every request to the API has to carry it as a bearer token.
 */
data class SyncSettings(
    val maxClockDrift: Duration = 5.minutes,
    val tombstoneRetention: Duration = 90.days,
    val apiToken: String? = null,
) {
    companion object {

        /**
         * Reads the settings from the environment variables `MAX_CLOCK_DRIFT_SECONDS`,
         * `TOMBSTONE_RETENTION_DAYS` and `API_TOKEN`. All of them are optional.
         *
         * @param env Looks up an environment variable by name.
         * @return The settings, with defaults for every variable that is not set.
         * @throws EnvVarError if a variable is set to something that is not a non-negative whole number.
         */
        fun fromEnvironment(env: (String) -> String? = System::getenv): SyncSettings {
            val defaults = SyncSettings()

            return SyncSettings(
                maxClockDrift = env.wholeNumber("MAX_CLOCK_DRIFT_SECONDS")?.seconds ?: defaults.maxClockDrift,
                tombstoneRetention = env.wholeNumber("TOMBSTONE_RETENTION_DAYS")?.days
                    ?: defaults.tombstoneRetention,
                apiToken = env("API_TOKEN")?.takeIf { it.isNotBlank() },
            )
        }

        private fun ((String) -> String?).wholeNumber(name: String): Long? {
            val raw = this(name)?.takeIf { it.isNotBlank() } ?: return null

            return raw.trim().toLongOrNull()?.takeIf { it >= 0 }
                ?: throw EnvVarError("$name must be a non-negative whole number, but is '$raw'")
        }
    }
}
