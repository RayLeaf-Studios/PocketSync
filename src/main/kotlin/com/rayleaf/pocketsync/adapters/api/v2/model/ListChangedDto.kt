package com.rayleaf.pocketsync.adapters.api.v2.model

import kotlinx.serialization.Serializable

/**
 * Data Transfer Object for the data of a `changed` event.
 *
 * @property cursor The version of the list. A device that already has this cursor need not sync.
 */
@Serializable
data class ListChangedDto(val cursor: Long)
