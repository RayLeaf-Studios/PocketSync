package com.rayleaf.pocketsync.adapters.shoppingrepository.model

import kotlinx.serialization.Serializable

@Serializable
data class CreationResponse(
    val id: String,
    val ok: Boolean,
)
