package com.rayleaf.pocketsync.adapters.shoppingrepository.model

import com.rayleaf.pocketsync.core.model.CrdtField
import com.rayleaf.pocketsync.core.model.ShoppingItem
import org.jetbrains.exposed.dao.LongEntity
import org.jetbrains.exposed.dao.LongEntityClass
import org.jetbrains.exposed.dao.id.EntityID
import org.jetbrains.exposed.dao.id.LongIdTable
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.transactions.transaction

private object ShoppingItems : LongIdTable("shopping_items") {
    val name = varchar("name", 255)
    val tag = varchar("tag", 255)
    val suggestedUnit = varchar("suggested_unit", 255).nullable()
    val amount = float("amount").nullable()
    val unit = varchar("unit", 255).nullable()
    val checked = bool("checked").default(false)

    init {
        transaction {
            SchemaUtils.create(ShoppingItems)
            for (i in 0..20)
                ShoppingItems.insert {
                    it[name] = "Test $i"
                    it[tag] = "Tag $i"
                    it[suggestedUnit] = "Suggested Unit $i"
                    it[amount] = i.toFloat()
                    it[unit] = "Unit $i"
                }
        }
    }
}

class ShoppingItemEntity(id: EntityID<Long>) : LongEntity(id) {
    companion object : LongEntityClass<ShoppingItemEntity>(ShoppingItems)

    var name by ShoppingItems.name
    var tag by ShoppingItems.tag
    var suggestedUnit by ShoppingItems.suggestedUnit
    var amount by ShoppingItems.amount
    var unit by ShoppingItems.unit
    var checked by ShoppingItems.checked

    fun toShoppingItem(): ShoppingItem =
        ShoppingItem(
            CrdtField(id.value),
            CrdtField(name),
            CrdtField(tag),
            CrdtField(suggestedUnit),
            CrdtField(amount),
            CrdtField(unit),
            CrdtField(checked)
        )
}