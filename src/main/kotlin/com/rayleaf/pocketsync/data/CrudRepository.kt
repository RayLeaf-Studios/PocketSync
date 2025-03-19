package com.rayleaf.pocketsync.data

interface CrudRepository<T> {

    /**
     * Creates a new entity in the repository.
     *
     * @param entity The entity to be created
     * @return The created entity, possibly with generated identifiers
     */
    fun create(entity: T): T

    /**
     * Reads an entity from the repository by its identifier.
     *
     * @param id The identifier of the entity to be read
     * @return The entity with the specified identifier
     */
    fun read(id: Int): T

    /**
     * Updates an existing entity in the repository.
     *
     * @param entity The entity to be updated
     * @return The updated entity
     */
    fun update(entity: T): T

    /**
     * Deletes an entity from the repository by its identifier.
     *
     * @param id The identifier of the entity to be deleted
     * @return The deleted entity
     */
    fun delete(id: Int): T

    /**
     * Lists all entities in the repository.
     *
     * @return A list of all entities
     */
    fun list(): List<T>
}