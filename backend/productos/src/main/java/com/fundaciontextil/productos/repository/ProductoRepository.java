package com.fundaciontextil.productos.repository;

import com.fundaciontextil.productos.model.Producto;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductoRepository extends JpaRepository<Producto, Long> {
}
