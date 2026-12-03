package com.fundaciontextil.productos.repository;

import com.fundaciontextil.productos.model.Cuenta;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CuentaRepository extends JpaRepository<Cuenta, Long> {
}
