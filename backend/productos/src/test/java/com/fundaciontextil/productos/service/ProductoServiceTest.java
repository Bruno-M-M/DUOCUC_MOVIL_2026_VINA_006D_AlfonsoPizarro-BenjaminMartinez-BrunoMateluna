package com.fundaciontextil.productos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fundaciontextil.productos.error.ApiException;
import com.fundaciontextil.productos.error.CodigoError;
import com.fundaciontextil.productos.model.Cuenta;
import com.fundaciontextil.productos.model.Producto;
import com.fundaciontextil.productos.model.ProductoRequest;
import com.fundaciontextil.productos.model.ProductoResponse;
import com.fundaciontextil.productos.repository.CuentaRepository;
import com.fundaciontextil.productos.repository.ProductoRepository;
import com.fundaciontextil.productos.seguridad.UsuarioAutenticado;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ProductoServiceTest {

    private static final UsuarioAutenticado DUENA = new UsuarioAutenticado(7L, "EMPRENDEDORA");
    private static final UsuarioAutenticado OTRA = new UsuarioAutenticado(9L, "EMPRENDEDORA");
    private static final ProductoRequest DATOS = new ProductoRequest("  Bolso de retazos ", "  ", 12000);

    @Mock
    private ProductoRepository productos;

    @Mock
    private CuentaRepository cuentas;

    @InjectMocks
    private ProductoService servicio;

    @Test
    void obtener_devuelve_el_producto() {
        when(productos.findById(3L)).thenReturn(Optional.of(productoDe(7L)));

        ProductoResponse respuesta = servicio.obtener(3L);

        assertThat(respuesta.id()).isEqualTo(3L);
        assertThat(respuesta.emprendedoraId()).isEqualTo(7L);
        assertThat(respuesta.precio()).isEqualTo(12000);
    }

    @Test
    void obtener_un_producto_que_no_existe_responde_NO_ENCONTRADO() {
        when(productos.findById(3L)).thenReturn(Optional.empty());

        assertCodigo(() -> servicio.obtener(3L), CodigoError.NO_ENCONTRADO);
    }

    @Test
    void crear_toma_la_duena_del_token_y_limpia_los_textos() {
        Cuenta validada = cuenta(true);
        when(cuentas.findById(7L)).thenReturn(Optional.of(validada));
        when(productos.save(any(Producto.class))).thenAnswer(i -> i.getArgument(0));

        ProductoResponse respuesta = servicio.crear(DUENA, DATOS);

        assertThat(respuesta.emprendedoraId()).isEqualTo(7L);
        assertThat(respuesta.nombre()).isEqualTo("Bolso de retazos");
        assertThat(respuesta.descripcion()).isNull();
    }

    @Test
    void crear_con_una_cuenta_que_no_es_emprendedora_validada_responde_PROHIBIDO() {
        Cuenta noValidada = cuenta(false);
        when(cuentas.findById(7L)).thenReturn(Optional.of(noValidada));

        assertCodigo(() -> servicio.crear(DUENA, DATOS), CodigoError.PROHIBIDO);
        verify(productos, never()).save(any());
    }

    @Test
    void crear_con_una_cuenta_que_no_existe_responde_PROHIBIDO() {
        when(cuentas.findById(7L)).thenReturn(Optional.empty());

        assertCodigo(() -> servicio.crear(DUENA, DATOS), CodigoError.PROHIBIDO);
    }

    @Test
    void actualizar_cambia_los_datos_de_la_duena() {
        Producto existente = productoDe(7L);
        when(productos.findById(3L)).thenReturn(Optional.of(existente));
        when(productos.save(existente)).thenReturn(existente);

        ProductoResponse respuesta = servicio.actualizar(3L, DUENA, new ProductoRequest("Mochila", "De lona", 20000));

        assertThat(respuesta.nombre()).isEqualTo("Mochila");
        assertThat(respuesta.descripcion()).isEqualTo("De lona");
        assertThat(respuesta.precio()).isEqualTo(20000);
        assertThat(respuesta.emprendedoraId()).isEqualTo(7L);
    }

    @Test
    void actualizar_un_producto_ajeno_responde_PROHIBIDO() {
        when(productos.findById(3L)).thenReturn(Optional.of(productoDe(7L)));

        assertCodigo(() -> servicio.actualizar(3L, OTRA, DATOS), CodigoError.PROHIBIDO);
        verify(productos, never()).save(any());
    }

    @Test
    void actualizar_un_producto_que_no_existe_responde_NO_ENCONTRADO() {
        when(productos.findById(3L)).thenReturn(Optional.empty());

        assertCodigo(() -> servicio.actualizar(3L, DUENA, DATOS), CodigoError.NO_ENCONTRADO);
    }

    @Test
    void eliminar_borra_el_producto_de_la_duena() {
        Producto existente = productoDe(7L);
        when(productos.findById(3L)).thenReturn(Optional.of(existente));

        servicio.eliminar(3L, DUENA);

        verify(productos).delete(existente);
    }

    @Test
    void eliminar_un_producto_ajeno_responde_PROHIBIDO() {
        when(productos.findById(3L)).thenReturn(Optional.of(productoDe(7L)));

        assertCodigo(() -> servicio.eliminar(3L, OTRA), CodigoError.PROHIBIDO);
        verify(productos, never()).delete(any());
    }

    @Test
    void eliminar_un_producto_que_no_existe_responde_NO_ENCONTRADO() {
        when(productos.findById(3L)).thenReturn(Optional.empty());

        assertCodigo(() -> servicio.eliminar(3L, DUENA), CodigoError.NO_ENCONTRADO);
    }

    private static Producto productoDe(Long emprendedoraId) {
        Producto producto = new Producto(emprendedoraId, "Bolso", "De retazos", 12000);
        ReflectionTestUtils.setField(producto, "id", 3L);
        return producto;
    }

    private static Cuenta cuenta(boolean validada) {
        Cuenta cuenta = mock(Cuenta.class);
        when(cuenta.esEmprendedoraValidada()).thenReturn(validada);
        return cuenta;
    }

    private static void assertCodigo(Runnable accion, CodigoError esperado) {
        assertThatThrownBy(accion::run)
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).codigo())
                .isEqualTo(esperado);
    }
}
