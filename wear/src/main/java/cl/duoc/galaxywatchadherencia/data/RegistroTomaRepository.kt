package cl.duoc.galaxywatchadherencia.data

import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.OffsetDateTime

class RegistroTomaRepository(private val dao: RegistroTomaDao) {

    fun tomasDelDia(fecha: String = LocalDate.now().toString()): Flow<List<RegistroToma>> =
        dao.tomasDelDia(fecha)

    fun historial(): Flow<List<RegistroToma>> = dao.historial()

    suspend fun programar(registro: RegistroToma): Long = dao.insertar(registro)

    /**
     * T19: Precarga el esquema de 3 horarios de ejemplo si no existen tomas para la fecha indicada.
     */
    suspend fun asegurarEsquemaDemo(fecha: String = LocalDate.now().toString()) {
        if (dao.contarTomasDelDia(fecha) > 0) return
        insertarEsquemaBase(fecha)
    }

    /**
     * Restablece el esquema de 3 horarios de ejemplo a estado PENDIENTE (exclusivo para modo demo).
     */
    suspend fun reiniciarEsquemaDemo(fecha: String = LocalDate.now().toString()) {
        dao.borrarTomasDelDia(fecha)
        insertarEsquemaBase(fecha)
    }

    private suspend fun insertarEsquemaBase(fecha: String) {
        val ahora = OffsetDateTime.now().toString()
        val esquema = listOf(
            RegistroToma(
                idPaciente = 1L,
                idMedicamento = 1L,
                nombreFarmaco = "Losartán",
                dosis = "50 mg",
                fechaProgramada = fecha,
                horaProgramada = "08:00",
                estado = Estado.PENDIENTE,
                fechaRegistro = ahora
            ),
            RegistroToma(
                idPaciente = 1L,
                idMedicamento = 2L,
                nombreFarmaco = "Metformina",
                dosis = "850 mg",
                fechaProgramada = fecha,
                horaProgramada = "14:00",
                estado = Estado.PENDIENTE,
                fechaRegistro = ahora
            ),
            RegistroToma(
                idPaciente = 1L,
                idMedicamento = 3L,
                nombreFarmaco = "Paracetamol",
                dosis = "500 mg",
                fechaProgramada = fecha,
                horaProgramada = "20:00",
                estado = Estado.PENDIENTE,
                fechaRegistro = ahora
            )
        )
        esquema.forEach { dao.insertar(it) }
    }

    suspend fun confirmar(idRegistro: Long): Result<Unit> = runCatching {
        val toma = dao.obtener(idRegistro) ?: error("La toma no existe")
        check(toma.estado == Estado.PENDIENTE) { "Esta toma ya fue registrada" }
        val ahora = OffsetDateTime.now().toString()
        dao.actualizar(
            toma.copy(
                estado = Estado.TOMADA,
                horaDeclarada = ahora,
                motivoOmision = null,
                motivoOtro = null,
                fechaRegistro = ahora
            )
        )
    }

    suspend fun omitir(
        idRegistro: Long,
        motivo: String,
        detalleOtro: String? = null
    ): Result<Unit> = runCatching {
        require(motivo.isNotBlank()) { "El motivo es obligatorio al omitir" }
        val toma = dao.obtener(idRegistro) ?: error("La toma no existe")
        check(toma.estado == Estado.PENDIENTE) { "Esta toma ya fue registrada" }
        val ahora = OffsetDateTime.now().toString()
        dao.actualizar(
            toma.copy(
                estado = Estado.OMITIDA,
                horaDeclarada = ahora,
                motivoOmision = motivo,
                motivoOtro = if (motivo == "OTRO") detalleOtro else null,
                fechaRegistro = ahora
            )
        )
    }
}
