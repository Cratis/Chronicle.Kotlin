```kotlin
import com.google.gson.TypeAdapter
import com.google.gson.annotations.JsonAdapter
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonWriter
import io.cratis.chronicle.schemas.JsonSchemaType

@JsonSchemaType(String::class)
@JsonAdapter(PostalCodeJsonAdapter::class)
data class PostalCode(val value: String)

class PostalCodeJsonAdapter : TypeAdapter<PostalCode>() {
    override fun read(reader: JsonReader): PostalCode = PostalCode(reader.nextString())

    override fun write(writer: JsonWriter, value: PostalCode) {
        writer.value(value.value)
    }
}
```
