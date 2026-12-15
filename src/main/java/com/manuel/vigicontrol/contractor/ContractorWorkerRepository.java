package com.manuel.vigicontrol.contractor;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ContractorWorkerRepository extends JpaRepository<ContractorWorkerEntity, Long>,
        JpaSpecificationExecutor<ContractorWorkerEntity> {

    boolean existsByDocument(String document);

    boolean existsByDocumentAndIdNot(String document, Long id);

    /** Empresas ya usadas, para el desplegable (evita "Eulen", "EULEN", "Eulen S.A."...) */
    @Query("select distinct w.company from ContractorWorkerEntity w order by w.company")
    List<String> findCompanies();
}
