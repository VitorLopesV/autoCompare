package br.com.autocompare.veiculo;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface VeiculoRepository
    extends JpaRepository<Veiculo, UUID>, JpaSpecificationExecutor<Veiculo> {

  java.util.List<Veiculo> findByLinkAnuncioIsNotNull();

  java.util.List<Veiculo> findByFipeConsultadoEmIsNullOrFipeConsultadoEmBefore(
      java.time.OffsetDateTime limite);
}
