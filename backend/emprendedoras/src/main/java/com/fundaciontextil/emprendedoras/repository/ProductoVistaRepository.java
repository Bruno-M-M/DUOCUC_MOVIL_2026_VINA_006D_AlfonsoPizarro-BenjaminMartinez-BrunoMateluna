package com.fundaciontextil.emprendedoras.repository;

import com.fundaciontextil.emprendedoras.model.ProductoVista;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductoVistaRepository extends JpaRepository<ProductoVista, Long> {
    List<ProductoVista> findByEmprendedoraId(Long emprendedoraId);
}