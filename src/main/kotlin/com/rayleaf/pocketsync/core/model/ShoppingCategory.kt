package com.rayleaf.pocketsync.core.model

data class ShoppingCategory(val name: String, val items: List<ShoppingItem>) : Mergeable
