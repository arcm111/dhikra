package io.github.arcm111.dhikra.data

import android.content.Context
import androidx.annotation.WorkerThread
import java.io.DataInputStream
import java.io.InputStream

/**
 * The world's outlines for the qibla compass's map (Natural Earth, public domain; built by
 * scripts/worldmap/build_world_map.py into assets/world_map.bin): the land's coasts, closed, and the
 * countries' borders, as lines. Coordinates in degrees.
 */
class WorldMap(val rings: List<Ring>) {

    /**
     * One outline: [latitudes] and [longitudes] point by point; [land] a coast, [saudi] Saudi
     * Arabia's outline (highlighted), else a border.
     */
    class Ring(val kind: Int, val latitudes: FloatArray, val longitudes: FloatArray) {
        val land: Boolean get() = kind == KIND_LAND
        val saudi: Boolean get() = kind == KIND_SAUDI
    }

    companion object {
        private const val ASSET = "world_map.bin"
        const val KIND_LAND = 0
        const val KIND_BORDER = 1
        const val KIND_SAUDI = 2

        @Volatile
        private var cached: WorldMap? = null

        /** The map, read once from the app's assets. */
        @WorkerThread
        fun load(context: Context): WorldMap =
            cached ?: context.assets.open(ASSET).use(::read).also { cached = it }

        /** Reads the format written by build_world_map.py. */
        fun read(input: InputStream): WorldMap {
            val data = DataInputStream(input.buffered())
            val magic = ByteArray(4).also(data::readFully)
            require(String(magic, Charsets.US_ASCII) == "DWM1") { "not a world map" }
            val rings = List(data.readInt()) {
                val kind = data.readByte().toInt()
                val count = data.readInt()
                val latitudes = FloatArray(count)
                val longitudes = FloatArray(count)
                for (i in 0 until count) {
                    latitudes[i] = data.readShort() / 100f
                    longitudes[i] = data.readShort() / 100f
                }
                Ring(kind, latitudes, longitudes)
            }
            return WorldMap(rings)
        }
    }
}
