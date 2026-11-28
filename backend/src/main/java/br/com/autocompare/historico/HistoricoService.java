package br.com.autocompare.historico;

import br.com.autocompare.comum.Pagina;
import br.com.autocompare.veiculo.Veiculo;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class HistoricoService {

  private static final ZoneId FUSO = ZoneId.systemDefault();

  private final EventoHistoricoRepository repositorio;

  /** Grava um evento do histórico do veículo. Nunca recebe valores inventados. */
  @Transactional
  public void registrar(
      Veiculo veiculo, String campo, String anterior, String novo, OrigemAlteracao origem) {
    EventoHistorico e = new EventoHistorico();
    e.setVeiculoId(veiculo.getId());
    e.setVeiculoDescricao(veiculo.descricao());
    e.setCampo(campo);
    e.setValorAnterior(anterior);
    e.setNovoValor(novo);
    e.setOrigem(origem);
    repositorio.save(e);
  }

  @Transactional(readOnly = true)
  public Pagina<EventoResposta> listar(
      OrigemAlteracao origem, LocalDate de, LocalDate ate, UUID veiculoId, Pageable pageable) {
    Specification<EventoHistorico> filtro =
        (root, query, cb) -> {
          List<Predicate> p = new ArrayList<>();
          if (origem != null) {
            p.add(cb.equal(root.get("origem"), origem));
          }
          if (de != null) {
            p.add(
                cb.greaterThanOrEqualTo(
                    root.get("ocorridoEm"), de.atStartOfDay(FUSO).toOffsetDateTime()));
          }
          if (ate != null) {
            p.add(
                cb.lessThan(
                    root.get("ocorridoEm"), ate.plusDays(1).atStartOfDay(FUSO).toOffsetDateTime()));
          }
          if (veiculoId != null) {
            p.add(cb.equal(root.get("veiculoId"), veiculoId));
          }
          return cb.and(p.toArray(new Predicate[0]));
        };
    return Pagina.de(repositorio.findAll(filtro, pageable), EventoResposta::de);
  }
}
