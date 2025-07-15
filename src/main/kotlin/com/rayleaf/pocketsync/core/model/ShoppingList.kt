package com.rayleaf.pocketsync.core.model

data class ShoppingList(val name: String, val list: Collection<ShoppingCategory>) : Mergeable
