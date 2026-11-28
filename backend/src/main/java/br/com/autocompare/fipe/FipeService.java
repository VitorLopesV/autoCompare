package br.com.autocompare.fipe;

import br.com.autocompare.historico.HistoricoService;
import br.com.autocompare.historico.OrigemAlteracao;
import br.com.autocompare.veiculo.Veiculo;
import br.com.autocompare.veiculo.VeiculoRepository;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class FipeService {

  private final FipeClient cliente;
  private final HistoricoService historico;
  private final VeiculoRepository veiculos;

  /**
   * Consulta a FIPE e grava o resultado no veículo. A mudança de valor vai para o histórico com
   * origem {@code BOT}. Se a fonte estiver fora do ar, nada muda e nada é lançado: o cadastro e a
   * edição seguem normalmente.
   *
   * @return {@code false} se a fonte não respondeu
   */
  @Transactional
  public boolean atualizar(Veiculo v) {
    Optional<FipeConsulta> consulta;
    try {
      consulta =
          cliente.consultar(
              v.getMarca(), v.getModelo(), v.getVersao(), v.getAno(), v.getCombustivel());
    } catch (FipeIndisponivelException e) {
      log.warn("FIPE indisponível para {}: {}", v.descricao(), e.getMessage());
      return false;
    }
    BigDecimal anterior = v.getFipeValor();
    BigDecimal novo = consulta.map(FipeConsulta::valor).orElse(null);
    v.setFipeValor(novo);
    v.setFipeMesReferencia(consulta.map(FipeConsulta::mesReferencia).orElse(null));
    v.setFipeConsultadoEm(OffsetDateTime.now());
    if (!iguais(anterior, novo)) {
      historico.registrar(
          v,
          "Valor FIPE",
          anterior == null ? null : anterior.toPlainString(),
          novo == null ? null : novo.toPlainString(),
          OrigemAlteracao.BOT);
    }
    return true;
  }

  @Transactional
  public boolean atualizarPorId(UUID id) {
    return veiculos.findById(id).map(this::atualizar).orElse(false);
  }

  private static boolean iguais(BigDecimal a, BigDecimal b) {
    return a == null ? b == null : b != null && a.compareTo(b) == 0;
  }
}
