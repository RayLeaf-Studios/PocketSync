package com.rayleaf.pocketsync.adapters.api.v2.model

import kotlinx.serialization.Serializable

/**
 * Data Transfer Object for the shopping list a share code stands for.
 *
 * @property listId The id of the shopping list, with which it is synced from then on.
 */
@Serializable
data class SharedListDto(val listId: String)
