package org.rsmod.api.account.character.inv

import dev.openrune.types.InvScope
import dev.or2.sql.OpenRuneSql
import jakarta.inject.Inject
import org.rsmod.api.account.character.CharacterDataStage
import org.rsmod.api.account.character.CharacterMetadataList
import org.rsmod.api.account.persistence.GamePersistenceRscmKeys
import org.rsmod.api.db.DatabaseConnection
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.vars.legacy
import org.rsmod.game.vars.legacyObjVars
import org.rsmod.objvars.ObjVars
import org.rsmod.objvars.UncheckedVarObj

private typealias CharacterInventory = CharacterInventoryData.Inventory

private typealias CharacterObj = CharacterInventoryData.Obj

private data class InventoryParent(
    val characterId: Int,
    val invDbKey: String,
)

private data class SavedObjVar(val varObjKey: String, val value: Int)

private data class SavedObj(
    val objKey: String,
    val count: Int,
    val legacyVars: Int,
    val vars: List<SavedObjVar>,
)

private data class SavedInventory(
    val internalName: String,
    val slots: List<SavedObj?>,
)

public class CharacterInventoryPipeline
@Inject
constructor(private val applier: CharacterInventoryApplier) : CharacterDataStage.Pipeline {
    override fun append(connection: DatabaseConnection, metadata: CharacterMetadataList) {
        val inventories = selectInventories(connection, metadata)

        // Avoid a malformed query if no inventories exist.
        if (inventories.isEmpty()) {
            metadata.add(applier, CharacterInventoryData(inventories))
            return
        }

        val rowInventories = inventories.associateBy { "${it.characterId}|${it.invDbKey}" }

        val placeholders = (0 until inventories.size).joinToString(",") { "?" }
        val select =
            connection.prepareStatement(
                OpenRuneSql.text(
                    "game/inventory/select_objs_in_ids.sql",
                    "__IN__" to placeholders,
                ),
            )

        select.use {
            it.setInt(1, metadata.characterId)
            inventories.forEachIndexed { index, inventory ->
                it.setString(2 + index, inventory.invDbKey)
            }
            it.executeQuery().use { resultSet ->
                while (resultSet.next()) {
                    val cid = resultSet.getInt("character_id")
                    val invDb = resultSet.getString("inv")
                    val slot = resultSet.getInt("slot")
                    val objKey = GamePersistenceRscmKeys.decodeObjKey(resultSet.getString("obj"))
                    val count = resultSet.getInt("count")
                    val vars = legacyObjVars(resultSet.getInt("vars"))

                    val inventory = rowInventories.getValue("$cid|$invDb")
                    inventory.objs[slot] = CharacterObj(objKey, count, vars)
                }
            }
        }

        selectObjVars(connection, metadata, inventories, rowInventories)

        metadata.add(applier, CharacterInventoryData(inventories))
    }

    @OptIn(UncheckedVarObj::class)
    private fun selectObjVars(
        connection: DatabaseConnection,
        metadata: CharacterMetadataList,
        inventories: List<CharacterInventory>,
        rowInventories: Map<String, CharacterInventory>,
    ) {
        val placeholders = inventories.joinToString(",") { "?" }
        val select =
            connection.prepareStatement(
                OpenRuneSql.text(
                    "game/inventory/select_obj_vars_in_ids.sql",
                    "__IN__" to placeholders,
                ),
            )

        select.use {
            it.setInt(1, metadata.characterId)
            inventories.forEachIndexed { index, inventory ->
                it.setString(2 + index, inventory.invDbKey)
            }
            it.executeQuery().use { resultSet ->
                while (resultSet.next()) {
                    val cid = resultSet.getInt("character_id")
                    val invDb = resultSet.getString("inv")
                    val slot = resultSet.getInt("slot")
                    val varobj =
                        GamePersistenceRscmKeys.decodeVarObjKey(resultSet.getString("varobj"))
                    val value = resultSet.getInt("value")

                    val objs = rowInventories.getValue("$cid|$invDb").objs
                    val obj = objs[slot]
                    if (varobj != null && obj != null) {
                        objs[slot] = obj.copy(vars = obj.vars.with(varobj, value))
                    }
                }
            }
        }
    }

    private fun selectInventories(
        connection: DatabaseConnection,
        metadata: CharacterMetadataList,
    ): List<CharacterInventory> {
        val inventories = ArrayList<CharacterInventory>(4)

        val select =
            connection.prepareStatement(
                OpenRuneSql.text("game/inventory/select_inventories_for_character.sql"),
            )

        select.use {
            it.setInt(1, metadata.characterId)
            it.executeQuery().use { resultSet ->
                while (resultSet.next()) {
                    val characterId = resultSet.getInt("character_id")
                    val invDbKey = resultSet.getString("inv_type")
                    val invKey = GamePersistenceRscmKeys.decodeInvTypeKey(invDbKey)
                    inventories += CharacterInventory(characterId, invDbKey, invKey)
                }
            }
        }

        return inventories
    }

    override fun capture(player: Player): CharacterDataStage.Save {
        val inventories = player.invMap.values
            .filter { it.type.scope == InvScope.Perm }
            .map { inventory ->
                SavedInventory(
                    inventory.internalName,
                    inventory.indices.map { slot ->
                        inventory[slot]?.let(::savedObj)
                    },
                )
            }
        return CharacterDataStage.Save { connection, characterId ->
            save(connection, characterId, inventories)
        }
    }

    private fun savedObj(obj: InvObj): SavedObj =
        SavedObj(
            objKey = GamePersistenceRscmKeys.encodeObjKey(obj.id),
            count = obj.count,
            legacyVars = obj.vars.legacy,
            vars = savedObjVars(obj.vars),
        )

    @OptIn(UncheckedVarObj::class)
    private fun savedObjVars(vars: ObjVars): List<SavedObjVar> {
        if (vars.isEmpty()) {
            return emptyList()
        }
        return buildList {
            vars.forEach { varobj, value ->
                val key = GamePersistenceRscmKeys.encodeVarObjKey(varobj)
                if (key != null) {
                    add(SavedObjVar(key, value))
                }
            }
        }
    }

    /**
     * Writes every slot, then replaces the character's obj vars. The vars are cleared first because
     * upserting a different obj into a slot does not cascade to the rows of the obj it replaces,
     * and inserted last because they reference the upserted obj rows.
     */
    private fun save(
        connection: DatabaseConnection,
        characterId: Int,
        persistentInvs: List<SavedInventory>,
    ) {
        deleteStaleInventories(connection, characterId, persistentInvs)
        deleteObjVars(connection, characterId)

        val delete =
            connection.prepareStatement(
                OpenRuneSql.text("game/inventory/delete_obj_by_inventory_slot.sql"),
            )

        // Note: Not all database engines support `ON CONFLICT`. This syntax works with our current
        // database setup (PostgreSQL), but may need to be adapted for others (e.g., mysql uses
        // `ON DUPLICATE KEY UPDATE` for similar functionality).
        val upsert =
            connection.prepareStatement(
                OpenRuneSql.text("game/inventory/upsert_inventory_obj.sql"),
            )

        delete.use { delete ->
            upsert.use { upsert ->
                for (inventory in persistentInvs) {
                    val invTypeKey = GamePersistenceRscmKeys.encodeInvTypeKey(inventory.internalName)

                    val parent = ensureInventoryRow(connection, characterId, invTypeKey)
                    if (parent == null) {
                        val message =
                            "Fatal error fetching inventory row for: ${inventory.internalName}"
                        throw IllegalStateException(message)
                    }

                    for (i in inventory.slots.indices) {
                        if (inventory.slots[i] == null) {
                            delete.setInt(1, parent.characterId)
                            delete.setString(2, parent.invDbKey)
                            delete.setInt(3, i)
                            delete.addBatch()
                        }
                    }

                    for (i in inventory.slots.indices) {
                        val obj = inventory.slots[i]
                        if (obj != null) {
                            upsert.setInt(1, parent.characterId)
                            upsert.setString(2, parent.invDbKey)
                            upsert.setInt(3, i)
                            upsert.setString(4, obj.objKey)
                            upsert.setInt(5, obj.count)
                            upsert.setInt(6, obj.legacyVars)
                            upsert.addBatch()
                        }
                    }
                }
                delete.executeBatch()
                upsert.executeBatch()
            }
        }

        insertObjVars(connection, characterId, persistentInvs)
    }

    private fun deleteObjVars(connection: DatabaseConnection, characterId: Int) {
        val delete =
            connection.prepareStatement(
                OpenRuneSql.text("game/inventory/delete_obj_vars_for_character.sql"),
            )

        delete.use {
            it.setInt(1, characterId)
            it.executeUpdate()
        }
    }

    private fun insertObjVars(
        connection: DatabaseConnection,
        characterId: Int,
        inventories: List<SavedInventory>,
    ) {
        val insert =
            connection.prepareStatement(
                OpenRuneSql.text("game/inventory/insert_inventory_obj_var.sql"),
            )

        insert.use {
            for (inventory in inventories) {
                val invTypeKey = GamePersistenceRscmKeys.encodeInvTypeKey(inventory.internalName)
                inventory.slots.forEachIndexed { slot, obj ->
                    for (saved in obj?.vars.orEmpty()) {
                        it.setInt(1, characterId)
                        it.setString(2, invTypeKey)
                        it.setInt(3, slot)
                        it.setString(4, saved.varObjKey)
                        it.setInt(5, saved.value)
                        it.addBatch()
                    }
                }
            }
            it.executeBatch()
        }
    }

    private fun deleteStaleInventories(
        connection: DatabaseConnection,
        characterId: Int,
        inventories: Collection<SavedInventory>,
    ) {
        // Important: This function assumes `inventory_objs` references `inventories` with
        // `ON DELETE CASCADE`, so deleting a parent inventory also deletes its associated
        // `inventory_objs` rows.
        if (inventories.isNotEmpty()) {
            val activeInvPlaceholders = (0 until inventories.size).joinToString(",") { "?" }
            val deleteStaleInventories =
                connection.prepareStatement(
                    OpenRuneSql.text(
                        "game/inventory/delete_inventories_not_in_types.sql",
                        "__IN__" to activeInvPlaceholders,
                    ),
                )

            deleteStaleInventories.use {
                it.setInt(1, characterId)
                inventories.forEachIndexed { index, inv ->
                    it.setString(2 + index, GamePersistenceRscmKeys.encodeInvTypeKey(inv.internalName))
                }
                it.executeUpdate()
            }
        } else {
            val deleteAllInventories =
                connection.prepareStatement(
                    OpenRuneSql.text("game/inventory/delete_all_inventories_for_character.sql"),
                )

            deleteAllInventories.use {
                it.setInt(1, characterId)
                it.executeUpdate()
            }
        }
    }

    private fun ensureInventoryRow(
        connection: DatabaseConnection,
        characterId: Int,
        invTypeKey: String,
    ): InventoryParent? {
        val insert =
            connection.prepareStatement(
                OpenRuneSql.text("game/inventory/insert_inventory_row_conflict_do_nothing.sql"),
            )

        insert.use {
            it.setInt(1, characterId)
            it.setString(2, invTypeKey)
            it.executeUpdate()
        }

        val select =
            connection.prepareStatement(
                OpenRuneSql.text("game/inventory/select_inventory_id.sql"),
            )

        select.use {
            it.setInt(1, characterId)
            it.setString(2, invTypeKey)
            return select.executeQuery().use { rs ->
                if (rs.next()) {
                    InventoryParent(
                        characterId = rs.getInt("character_id"),
                        invDbKey = rs.getString("inv"),
                    )
                } else {
                    null
                }
            }
        }
    }
}
