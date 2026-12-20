package cl.duoc.galaxywatchadherencia.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object Estado {
    const val TOMADA = "TOMADA"
    const val OMITIDA = "OMITIDA"
    const val PENDIENTE = "PENDIENTE"
}

@Entity(
    tableName = "registro_toma",
    indices = [
        Index(
            value = ["id_paciente", "id_medicamento", "fecha_programada", "hora_programada"],
            unique = true
        )
    ]
)
data class RegistroToma(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id_registro") val idRegistro: Long = 0,
    @ColumnInfo(name = "id_paciente") val idPaciente: Long,
    @ColumnInfo(name = "id_medicamento") val idMedicamento: Long,
    @ColumnInfo(name = "nombre_farmaco") val nombreFarmaco: String,
    val dosis: String,
    @ColumnInfo(name = "fecha_programada") val fechaProgramada: String,
    @ColumnInfo(name = "hora_programada") val horaProgramada: String,
    @ColumnInfo(name = "hora_declarada") val horaDeclarada: String? = null,
    val estado: String = Estado.PENDIENTE,
    @ColumnInfo(name = "motivo_omision") val motivoOmision: String? = null,
    @ColumnInfo(name = "motivo_otro") val motivoOtro: String? = null,
    @ColumnInfo(name = "fecha_registro") val fechaRegistro: String
)
