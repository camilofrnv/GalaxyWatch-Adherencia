package cl.duoc.galaxywatchadherencia.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RegistroTomaDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertar(registro: RegistroToma): Long

    @Query("SELECT * FROM registro_toma WHERE id_registro = :id")
    suspend fun obtener(id: Long): RegistroToma?

    @Update
    suspend fun actualizar(registro: RegistroToma)

    @Query("SELECT * FROM registro_toma ORDER BY fecha_programada DESC, hora_programada DESC")
    fun historial(): Flow<List<RegistroToma>>
}