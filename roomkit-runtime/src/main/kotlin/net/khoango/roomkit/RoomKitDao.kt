package net.khoango.roomkit

/**
 * Marks an interface whose RoomKit methods should be converted into a Room DAO.
 *
 * KSP generates a sibling interface named `<OriginalName>_RoomKit` annotated with
 * Room's `@Dao`. The generated interface overrides each RoomKit method with the
 * corresponding Room annotation.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.BINARY)
public annotation class RoomKitDao
