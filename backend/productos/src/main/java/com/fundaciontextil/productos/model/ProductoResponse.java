package com.fundaciontextil.productos.model;

public record ProductoResponse(
        Long id,
        Long emprendedoraId,
        String nombre,
        String descripcion,
        Integer precio) {

    public static ProductoResponse de(Producto producto) {
        return new ProductoResponse(
                producto.getId(),
                producto.getEmprendedoraId(),
                producto.getNombre(),
                producto.getDescripcion(),
                producto.getPrecio());
    }
}
