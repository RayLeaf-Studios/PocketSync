package com.rayleaf.pocketsync.adapters.shoppingrepository.model

import com.rayleaf.pocketsync.core.model.CrdtField
import org.bson.codecs.pojo.annotations.BsonId
import org.bson.types.ObjectId

/**
 * Entity representing a shopping item.
 *
 * @property name The name of the shopping item.
 * @property suggestedUnit The suggested unit for the shopping item.
 * @property amount The amount of the shopping item.
 * @property unit The unit of the shopping item.
 * @property checked Whether the shopping item is checked or not.
 */
data class ShoppingItemEntity(
    @param:BsonId
    val id: ObjectId?,
    val name: CrdtField<String>,
    val suggestedUnit: CrdtField<String?>,
    val amount: CrdtField<Float?>,
    val unit: CrdtField<String?>,
    val checked: CrdtField<Boolean>,
)
