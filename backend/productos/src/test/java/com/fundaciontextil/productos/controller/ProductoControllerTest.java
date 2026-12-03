package com.fundaciontextil.productos.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fundaciontextil.productos.error.ApiException;
import com.fundaciontextil.productos.error.CodigoError;
import com.fundaciontextil.productos.model.ProductoRequest;
import com.fundaciontextil.productos.model.ProductoResponse;
import com.fundaciontextil.productos.seguridad.Autenticacion;
import com.fundaciontextil.productos.seguridad.UsuarioAutenticado;
import com.fundaciontextil.productos.service.ProductoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ProductoController.class)
class ProductoControllerTest {

    private static final ProductoResponse BOLSO = new ProductoResponse(3L, 7L, "Bolso", "De retazos", 12000);
    private static final UsuarioAutenticado DUENA = new UsuarioAutenticado(7L, "EMPRENDEDORA");
    private static final String CUERPO_VALIDO = """
            {"nombre":"Bolso","descripcion":"De retazos","precio":12000}
            """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ProductoService servicio;

    @MockitoBean
    private Autenticacion autenticacion;

    @Test
    void obtener_no_pide_token_y_responde_el_producto() throws Exception {
        when(servicio.obtener(3L)).thenReturn(BOLSO);

        mvc.perform(get("/productos/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.emprendedoraId").value(7))
                .andExpect(jsonPath("$.nombre").value("Bolso"))
                .andExpect(jsonPath("$.precio").value(12000));
    }

    @Test
    void obtener_un_producto_que_no_existe_responde_404() throws Exception {
        when(servicio.obtener(99L)).thenThrow(new ApiException(CodigoError.NO_ENCONTRADO));

        mvc.perform(get("/productos/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("NO_ENCONTRADO"));
    }

    @Test
    void no_existe_un_catalogo_general() throws Exception {
        mvc.perform(get("/productos"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("NO_ENCONTRADO"));
    }

    @Test
    void un_id_que_no_es_numero_responde_DATOS_INVALIDOS() throws Exception {
        mvc.perform(get("/productos/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("DATOS_INVALIDOS"));
    }

    @Test
    void crear_responde_201_usando_el_token() throws Exception {
        when(autenticacion.requerir("Bearer abc")).thenReturn(DUENA);
        when(servicio.crear(eq(DUENA), any(ProductoRequest.class))).thenReturn(BOLSO);

        mvc.perform(post("/productos").header(HttpHeaders.AUTHORIZATION, "Bearer abc")
                        .contentType(MediaType.APPLICATION_JSON).content(CUERPO_VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.emprendedoraId").value(7));
    }

    @Test
    void crear_ignora_una_emprendedoraId_enviada_en_el_cuerpo() throws Exception {
        when(autenticacion.requerir("Bearer abc")).thenReturn(DUENA);
        when(servicio.crear(eq(DUENA), eq(new ProductoRequest("Bolso", null, 12000)))).thenReturn(BOLSO);

        mvc.perform(post("/productos").header(HttpHeaders.AUTHORIZATION, "Bearer abc")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Bolso\",\"precio\":12000,\"emprendedoraId\":99}"))
                .andExpect(status().isCreated());
    }

    @Test
    void crear_sin_token_responde_401() throws Exception {
        when(autenticacion.requerir(null)).thenThrow(new ApiException(CodigoError.NO_AUTENTICADO));

        mvc.perform(post("/productos").contentType(MediaType.APPLICATION_JSON).content(CUERPO_VALIDO))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("NO_AUTENTICADO"));
    }

    @Test
    void crear_sin_ser_emprendedora_validada_responde_403() throws Exception {
        when(autenticacion.requerir("Bearer abc")).thenReturn(DUENA);
        when(servicio.crear(eq(DUENA), any())).thenThrow(new ApiException(CodigoError.PROHIBIDO));

        mvc.perform(post("/productos").header(HttpHeaders.AUTHORIZATION, "Bearer abc")
                        .contentType(MediaType.APPLICATION_JSON).content(CUERPO_VALIDO))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("PROHIBIDO"));
    }

    @Test
    void crear_con_datos_invalidos_responde_DATOS_INVALIDOS() throws Exception {
        for (String cuerpo : new String[] {
            "{\"nombre\":\"\",\"precio\":1000}",
            "{\"nombre\":\"   \",\"precio\":1000}",
            "{\"precio\":1000}",
            "{\"nombre\":\"Bolso\"}",
            "{\"nombre\":\"Bolso\",\"precio\":0}",
            "{\"nombre\":\"Bolso\",\"precio\":-5}",
            "{\"nombre\":\"Bolso\",\"precio\":\"caro\"}"
        }) {
            mvc.perform(post("/productos").header(HttpHeaders.AUTHORIZATION, "Bearer abc")
                            .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("DATOS_INVALIDOS"));
        }
        verify(servicio, never()).crear(any(), any());
    }

    @Test
    void la_descripcion_es_opcional() throws Exception {
        when(autenticacion.requerir("Bearer abc")).thenReturn(DUENA);
        when(servicio.crear(eq(DUENA), any())).thenReturn(BOLSO);

        mvc.perform(post("/productos").header(HttpHeaders.AUTHORIZATION, "Bearer abc")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"Bolso\",\"precio\":1}"))
                .andExpect(status().isCreated());
    }

    @Test
    void actualizar_responde_200() throws Exception {
        when(autenticacion.requerir("Bearer abc")).thenReturn(DUENA);
        when(servicio.actualizar(eq(3L), eq(DUENA), any(ProductoRequest.class))).thenReturn(BOLSO);

        mvc.perform(put("/productos/3").header(HttpHeaders.AUTHORIZATION, "Bearer abc")
                        .contentType(MediaType.APPLICATION_JSON).content(CUERPO_VALIDO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Bolso"));
    }

    @Test
    void actualizar_un_producto_ajeno_responde_403() throws Exception {
        when(autenticacion.requerir("Bearer abc")).thenReturn(DUENA);
        when(servicio.actualizar(eq(3L), eq(DUENA), any())).thenThrow(new ApiException(CodigoError.PROHIBIDO));

        mvc.perform(put("/productos/3").header(HttpHeaders.AUTHORIZATION, "Bearer abc")
                        .contentType(MediaType.APPLICATION_JSON).content(CUERPO_VALIDO))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("PROHIBIDO"));
    }

    @Test
    void actualizar_con_precio_cero_responde_DATOS_INVALIDOS() throws Exception {
        mvc.perform(put("/productos/3").header(HttpHeaders.AUTHORIZATION, "Bearer abc")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"Bolso\",\"precio\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("DATOS_INVALIDOS"));
    }

    @Test
    void eliminar_responde_204_sin_cuerpo() throws Exception {
        when(autenticacion.requerir("Bearer abc")).thenReturn(DUENA);

        mvc.perform(delete("/productos/3").header(HttpHeaders.AUTHORIZATION, "Bearer abc"))
                .andExpect(status().isNoContent());
        verify(servicio).eliminar(3L, DUENA);
    }

    @Test
    void eliminar_sin_token_responde_401() throws Exception {
        when(autenticacion.requerir(null)).thenThrow(new ApiException(CodigoError.NO_AUTENTICADO));

        mvc.perform(delete("/productos/3"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("NO_AUTENTICADO"));
        verify(servicio, never()).eliminar(any(), any());
    }

    @Test
    void eliminar_un_producto_ajeno_responde_403() throws Exception {
        when(autenticacion.requerir("Bearer abc")).thenReturn(DUENA);
        org.mockito.Mockito.doThrow(new ApiException(CodigoError.PROHIBIDO)).when(servicio).eliminar(3L, DUENA);

        mvc.perform(delete("/productos/3").header(HttpHeaders.AUTHORIZATION, "Bearer abc"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("PROHIBIDO"));
    }
}
