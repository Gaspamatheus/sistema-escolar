package br.com.sistemaescolar.repository;

import br.com.sistemaescolar.entity.Anexo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface AnexoRepository extends JpaRepository<Anexo, Long>, JpaSpecificationExecutor<Anexo> {
}
