package com.fundaciontextil.usuarios.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RutTest {

    @ParameterizedTest
    @ValueSource(strings = {"12.345.678-5", "12345678-5", "123456785", "10.000.013-K", "10000013k", "7.000.000-8", "10.000.004-0"})
    void acepta_ruts_con_digito_verificador_correcto(String rut) {
        assertThat(Rut.esValido(rut)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"12.345.678-4", "10.000.013-1", "123", "12.345.678", "abc", "", "1234567890-1"})
    void rechaza_ruts_mal_formados_o_con_digito_incorrecto(String rut) {
        assertThat(Rut.esValido(rut)).isFalse();
    }

    @Test
    void normalizar_quita_puntos_y_guion_y_pasa_la_k_a_mayuscula() {
        assertThat(Rut.normalizar(" 10.000.013-k ")).isEqualTo("10000013K");
    }
}
