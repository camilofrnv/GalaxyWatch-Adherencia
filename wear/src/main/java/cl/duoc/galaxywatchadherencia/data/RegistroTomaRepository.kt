package cl.duoc.galaxywatchadherencia.data

import java.time.OffsetDateTime

class RegistroTomaRepository(private val dao: RegistroTomaDao) {

    suspend fun programar(registro: RegistroToma): Long = dao.insertar(registro)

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