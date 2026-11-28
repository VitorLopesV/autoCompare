package br.com.autocompare.veiculo;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FotoRepository extends JpaRepository<Foto, UUID> {
  List<Foto> findByVeiculoIdOrderByOrdemAscCriadoEmAsc(UUID veiculoId);

  List<Foto> findByVeiculoIdInOrderByOrdemAscCriadoEmAsc(java.util.Collection<UUID> veiculoIds);
}
