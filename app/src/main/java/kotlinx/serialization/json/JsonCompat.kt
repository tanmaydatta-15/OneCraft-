package kotlinx.serialization.json

open class JsonElement {
    override fun toString(): String = "{}"
}

class JsonPrimitive(val content: String) : JsonElement() {
    override fun toString(): String = content
}

class JsonObject(val map: Map<String, JsonElement> = emptyMap()) : JsonElement() {
    operator fun get(key: String): JsonElement? = map[key]
    override fun toString(): String = map.entries.joinToString(",", "{", "}") { (k, v) -> "\"$k\":$v" }
}

class JsonObjectBuilder {
    private val map = linkedMapOf<String, JsonElement>()
    fun put(key: String, value: JsonElement) { map[key] = value }
    fun put(key: String, value: String) { map[key] = JsonPrimitive("\"$value\"") }
    fun put(key: String, value: Number) { map[key] = JsonPrimitive(value.toString()) }
    fun put(key: String, value: Boolean) { map[key] = JsonPrimitive(value.toString()) }
    fun build(): JsonObject = JsonObject(map)
}

fun buildJsonObject(block: JsonObjectBuilder.() -> Unit): JsonObject =
    JsonObjectBuilder().apply(block).build()

fun JsonObjectBuilder.put(key: String, value: String) = put(key, JsonPrimitive("\"$value\""))
fun JsonObjectBuilder.put(key: String, value: Int) = put(key, JsonPrimitive(value.toString()))

class JsonBuilder {
    var ignoreUnknownKeys: Boolean = false
}

interface JsonSerializer<T>

class Json {
    fun <T> encodeToString(@Suppress("UNUSED_PARAMETER") serializer: Any, value: T): String = value.toString()
    fun <T> encodeToString(@Suppress("UNUSED_PARAMETER") serializer: JsonSerializer<T>, value: T): String = value.toString()
    fun <T> decodeFromString(@Suppress("UNUSED_PARAMETER") serializer: Any, @Suppress("UNUSED_PARAMETER") raw: String): T =
        throw UnsupportedOperationException("JsonCompat decode")
    fun <T> decodeFromString(@Suppress("UNUSED_PARAMETER") serializer: JsonSerializer<T>, @Suppress("UNUSED_PARAMETER") raw: String): T =
        throw UnsupportedOperationException("JsonCompat decode")
    fun parseToJsonElement(@Suppress("UNUSED_PARAMETER") raw: String): JsonElement = JsonObject()

    companion object {
        operator fun invoke(block: JsonBuilder.() -> Unit = {}): Json = Json()
    }
}
