package dev.gm05.consecutivepractices.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.google.gson.Gson
import com.google.gson.JsonParser
import dev.gm05.consecutivepractices.domain.EvolutionStage
import dev.gm05.consecutivepractices.domain.Pokemon
import dev.gm05.consecutivepractices.domain.pokemonSlug
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class FavoritePokemon(val pokemon: Pokemon, val sprite: ByteArray?)

internal class FavoritePokemonStorage(context: Context, private val api: PokeApi) {
    private val database = FavoritesDatabase(context)
    private val gson = Gson()

    suspend fun getAll(): List<FavoritePokemon> = withContext(Dispatchers.IO) {
        database.readableDatabase.rawQuery("SELECT pokemon, sprite FROM favorites ORDER BY id", null)
            .use { rows ->
                buildList {
                    while (rows.moveToNext()) {
                        add(FavoritePokemon(readPokemon(rows.getString(0)), rows.getBlob(1)))
                    }
                }
            }
    }

    suspend fun add(pokemon: Pokemon, savedSprite: ByteArray?): FavoritePokemon =
        withContext(Dispatchers.IO) {
            val sprite = savedSprite ?: pokemon.summary.spriteUrl?.let { url ->
                try {
                    api.getSprite(url)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    null
                }
            }
            val row = ContentValues().apply {
                put("id", pokemon.summary.id)
                put("pokemon", gson.toJson(pokemon))
                put("sprite", sprite)
            }
            database.writableDatabase.insertWithOnConflict("favorites", null, row, SQLiteDatabase.CONFLICT_REPLACE)
                .also { check(it != -1L) }
            FavoritePokemon(pokemon, sprite)
        }

    suspend fun remove(id: Int) = withContext(Dispatchers.IO) {
        database.writableDatabase.delete("favorites", "id = ?", arrayOf(id.toString()))
    }

    private fun readPokemon(json: String): Pokemon {
        val snapshot = JsonParser.parseString(json).asJsonObject
        val pokemon = gson.fromJson(snapshot, Pokemon::class.java)
        if (!snapshot.has("evolutionPaths")) return pokemon

        val paths = gson.fromJson(snapshot, LegacyEvolution::class.java).evolutionPaths
        return pokemon.copy(
            species = pokemon.summary.name.pokemonSlug(),
            evolution = legacyStages(paths).firstOrNull(),
        )
    }

    private fun legacyStages(paths: List<List<String>>): List<EvolutionStage> =
        paths.filter { it.isNotEmpty() }.groupBy { it.first() }.map { (name, branches) ->
            EvolutionStage(
                species = name.pokemonSlug(),
                spriteUrl = null,
                evolvesTo = legacyStages(branches.map { it.drop(1) }),
            )
        }

    private data class LegacyEvolution(val evolutionPaths: List<List<String>>)
}

private class FavoritesDatabase(context: Context) : SQLiteOpenHelper(context, "favorites.db", null, 1) {
    override fun onCreate(database: SQLiteDatabase) {
        database.execSQL(
            """
            CREATE TABLE favorites (
                id INTEGER PRIMARY KEY,
                pokemon TEXT NOT NULL,
                sprite BLOB
            )
            """.trimIndent(),
        )
    }

    override fun onUpgrade(database: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        error("Missing favorites database migration from version $oldVersion to $newVersion")
    }
}
