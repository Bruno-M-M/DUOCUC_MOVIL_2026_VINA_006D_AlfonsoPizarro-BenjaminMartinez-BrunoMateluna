package com.fundaciontextil.data.remote

import com.fundaciontextil.data.model.Emprendimiento

class FichaRemoteRepository(
    private val api: ApiService,
) {

    // POST /emprendedoras: el servidor liga la ficha al usuario del token.
    suspend fun enviar(emprendimiento: Emprendimiento): ResultadoRemoto<Long> = llamarApi {
        api.enviarFicha(
            FichaEmprendedoraDto(
                emprendimiento = emprendimiento.nombreComercial.trim(),
                region = emprendimiento.region,
                comuna = emprendimiento.comuna,
                categorias = emprendimiento.categorias.toList(),
            ),
        ).id
    }
}
