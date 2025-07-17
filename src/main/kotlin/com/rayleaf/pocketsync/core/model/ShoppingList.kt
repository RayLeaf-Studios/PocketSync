package com.rayleaf.pocketsync.core.model

data class ShoppingList(val name: String, val content: Collection<ShoppingCategory>) : Mergeable
