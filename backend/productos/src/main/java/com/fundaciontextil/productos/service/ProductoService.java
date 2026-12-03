package com.fundaciontextil.productos.service;

import com.fundaciontextil.productos.error.ApiException;
import com.fundaciontextil.productos.error.CodigoError;
import com.fundaciontextil.productos.model.Producto;
import com.fundaciontextil.productos.model.ProductoRequest;
import com.fundaciontextil.productos.model.ProductoResponse;
import com.fundaciontextil.productos.repository.CuentaRepository;
import com.fundaciontextil.productos.repository.ProductoRepository;
import com.fundaciontextil.productos.seguridad.UsuarioAutenticado;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductoService {

    private final ProductoRepository productos;
    private final CuentaRepository cuentas;

    public ProductoService(ProductoRepository productos, CuentaRepository cuentas) {
        this.productos = productos;
        this.cuentas = cuentas;
    }

    @Transactional(readOnly = true)
    public ProductoResponse obtener(Long id) {
        return ProductoResponse.de(buscar(id));
    }

    /** La dueña sale del token, nunca del cuerpo. Solo una emprendedora VALIDADA puede publicar. */
    @Transactional
    public ProductoResponse crear(UsuarioAutenticado solicitante, ProductoRequest datos) {
        boolean puedePublicar = cuentas.findById(solicitante.id())
                .map(cuenta -> cuenta.esEmprendedoraValidada())
                .orElse(false);
        if (!puedePublicar) {
            throw new ApiException(CodigoError.PROHIBIDO);
        }
        Producto nuevo = new Producto(solicitante.id(), datos.nombre().trim(), vacioANulo(datos.descripcion()), datos.precio());
        return ProductoResponse.de(productos.save(nuevo));
    }

    @Transactional
    public ProductoResponse actualizar(Long id, UsuarioAutenticado solicitante, ProductoRequest datos) {
        Producto producto = buscarDeLaDuena(id, solicitante);
        producto.actualizar(datos.nombre().trim(), vacioANulo(datos.descripcion()), datos.precio());
        return ProductoResponse.de(productos.save(producto));
    }

    @Transactional
    public void eliminar(Long id, UsuarioAutenticado solicitante) {
        productos.delete(buscarDeLaDuena(id, solicitante));
    }

    private Producto buscar(Long id) {
        return productos.findById(id).orElseThrow(() -> new ApiException(CodigoError.NO_ENCONTRADO));
    }

    private Producto buscarDeLaDuena(Long id, UsuarioAutenticado solicitante) {
        Producto producto = buscar(id);
        if (!producto.getEmprendedoraId().equals(solicitante.id())) {
            throw new ApiException(CodigoError.PROHIBIDO);
        }
        return producto;
    }

    private static String vacioANulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
