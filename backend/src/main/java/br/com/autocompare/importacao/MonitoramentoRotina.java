package br.com.autocompare.importacao;

import br.com.autocompare.veiculo.Veiculo;
import br.com.autocompare.veiculo.VeiculoRepository;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** Verifica os anúncios de todos os veículos que têm link, a cada 12 horas. */
@Component
@RequiredArgsConstructor
@Slf4j
public class MonitoramentoRotina {

  public static final String NOME = "anuncios";
  public static final Duration INTERVALO = Duration.ofHours(12);

  private final VeiculoRepository veiculos;
  private final MonitoramentoAnuncios monitoramento;

  public void verificarTodos() {
    int verificados = 0;
    for (Veiculo v : veiculos.findByLinkAnuncioIsNotNull()) {
      if (monitoramento.verificar(v.getId())) {
        verificados++;
      }
    }
    log.info("Monitoramento de anúncios: {} verificado(s).", verificados);
  }
}
