package com.rayleaf.pocketsync.adapters.shoppingrepository.model

import org.bson.codecs.pojo.annotations.BsonId

/**
 * Entity representing a shopping list. One document holds the whole list, so a list is always read and
 * written as one unit.
 *
 * @property id The UUID of the shopping list.
 * @property version Counts the changes to this document. A write only succeeds if it still matches.
 * @property purgedThrough The highest item version of any tombstone that was dropped.
 * @property name The name of the shopping list.
 * @property categoryOrder The category order of the shopping list, if one was set.
 * @property items The items of the shopping list by item id.
 */
data class ShoppingListEntity(
    @param:BsonId
    val id: String,
    val version: Long,
    val purgedThrough: Long,
    val name: TextFieldEntity,
    val categoryOrder: TextListFieldEntity?,
    val items: Map<String, ShoppingItemEntity>,
)
