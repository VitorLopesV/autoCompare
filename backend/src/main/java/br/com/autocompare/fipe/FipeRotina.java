package br.com.autocompare.fipe;

import br.com.autocompare.veiculo.Veiculo;
import br.com.autocompare.veiculo.VeiculoRepository;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** Atualiza a FIPE dos veículos cuja última consulta tem mais de 7 dias (ver docs/DECISOES.md). */
@Component
@RequiredArgsConstructor
@Slf4j
public class FipeRotina {

  public static final String NOME = "fipe";
  public static final Duration INTERVALO = Duration.ofHours(24);
  public static final Duration VALIDADE_DA_CONSULTA = Duration.ofDays(7);

  private final VeiculoRepository veiculos;
  private final FipeService servico;

  public void atualizarVencidos() {
    OffsetDateTime limite = OffsetDateTime.now().minus(VALIDADE_DA_CONSULTA);
    List<Veiculo> vencidos = veiculos.findByFipeConsultadoEmIsNullOrFipeConsultadoEmBefore(limite);
    int atualizados = 0;
    for (Veiculo v : vencidos) {
      if (!servico.atualizarPorId(v.getId())) {
        // Fonte fora do ar: tenta de novo na próxima rodada, sem insistir veículo a veículo.
        log.warn("Rotina FIPE interrompida: a fonte não respondeu.");
        throw new FipeIndisponivelException("Fonte FIPE fora do ar", null);
      }
      atualizados++;
    }
    log.info("Rotina FIPE: {} veículo(s) consultado(s).", atualizados);
  }
}
