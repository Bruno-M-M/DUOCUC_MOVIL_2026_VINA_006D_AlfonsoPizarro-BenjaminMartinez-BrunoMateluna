package com.fundaciontextil.usuarios.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class HasheadorTest {

    @Test
    void la_clave_nunca_se_guarda_en_texto_plano_y_se_puede_verificar() {
        String sal = Hasheador.generarSal();
        String hash = Hasheador.hashClave("telar2030", sal);

        assertThat(hash).doesNotContain("telar2030");
        assertThat(Hasheador.claveCoincide("telar2030", sal, hash)).isTrue();
        assertThat(Hasheador.claveCoincide("telar2031", sal, hash)).isFalse();
    }

    @Test
    void la_misma_clave_con_otra_sal_da_otro_hash() {
        assertThat(Hasheador.hashClave("telar2030", Hasheador.generarSal()))
                .isNotEqualTo(Hasheador.hashClave("telar2030", Hasheador.generarSal()));
    }

    @Test
    void el_mismo_rut_escrito_distinto_da_el_mismo_hash() {
        assertThat(Hasheador.hashRut("12.345.678-5")).isEqualTo(Hasheador.hashRut("123456785"));
        assertThat(Hasheador.hashRut("12.345.678-5")).isNotEqualTo(Hasheador.hashRut("11.111.111-1"));
    }
}
