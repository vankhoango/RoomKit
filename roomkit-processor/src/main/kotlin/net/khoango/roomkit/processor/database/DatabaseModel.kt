package net.khoango.roomkit.processor.database

/**
 * Represents an analyzed RoomKit database declaration.
 */
internal data class DatabaseModel(
    val packageName: String,
    val simpleName: String,
    val qualifiedName: String,
    val entities: List<String>,
    val version: Int,
    val exportSchema: Boolean,
    val daoAccessors: List<DaoAccessorModel>,
) {

    val generatedName: String
        get() = "${simpleName}_RoomKit"

    val factoryFileName: String
        get() = "${simpleName}_RoomKitFactory"

    val factoryFunctionName: String
        get() = "build${simpleName}"

    val inMemoryFactoryFunctionName: String
        get() = "buildInMemory${simpleName}"
}

/**
 * Represents a database function that exposes a RoomKit DAO.
 */
internal data class DaoAccessorModel(
    val name: String,
    val returnType: String,
    val generatedReturnType: String,
)