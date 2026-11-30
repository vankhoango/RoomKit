
package net.khoango.roomkit

import kotlin.reflect.KClass

/**
 * Marks a database declaration for RoomKit code generation.
 *
 * RoomKit generates a Room-compatible database subclass
 * that connects developer-defined DAOs to generated DAOs.
 *
 * @property entities The entities included in the database.
 * @property version The database schema version.
 * @property exportSchema Whether Room should export the database schema.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class RoomKitDatabase(
    val entities: Array<KClass<*>>,
    val version: Int,
    val exportSchema: Boolean = true
)
