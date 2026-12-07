package org.macrofocus.kts.samples

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.locationtech.jts.geom.Geometry
import org.macrofocus.kts.GeometryGeoJsonSerializer
import org.macrofocus.kts.wkt
import kotlin.test.Test
import kotlin.test.assertEquals

// tag::serialization[]
@Serializable
data class Parcel(
    val id: Int,
    @Serializable(with = GeometryGeoJsonSerializer::class) val shape: Geometry,
)
// end::serialization[]

class SerializationSample {
    @Test
    fun serialization() {
        // tag::serialization-use[]
        val parcel = Parcel(7, wkt("POLYGON ((0 0, 1 0, 1 1, 0 0))"))
        val json = Json.encodeToString(Parcel.serializer(), parcel)
        println(json)   // {"id":7,"shape":{"type":"Polygon","coordinates":[[[0,0],[1,0],[1,1],[0,0]]]}}
        val back = Json.decodeFromString(Parcel.serializer(), json)
        println(back.shape.equalsExact(parcel.shape))   // true
        // end::serialization-use[]
        assertEquals(true, back.shape.equalsExact(parcel.shape))
    }
}
