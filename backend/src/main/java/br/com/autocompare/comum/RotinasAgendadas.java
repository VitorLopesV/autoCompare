package br.com.autocompare.comum;

import br.com.autocompare.fipe.FipeRotina;
import br.com.autocompare.importacao.MonitoramentoRotina;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Confere as rotinas automáticas logo depois de ligar e depois a cada hora. Cada rotina só roda se
 * já passou o intervalo dela desde a última vez (ver {@link ExecutorDeRotinas}).
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
    name = "autocompare.rotinas.ativas",
    havingValue = "true",
    matchIfMissing = true)
public class RotinasAgendadas {

  private final ExecutorDeRotinas executor;
  private final FipeRotina fipe;
  private final MonitoramentoRotina monitoramento;

  @Scheduled(
      initialDelayString = "${autocompare.rotinas.atraso-inicial:PT15S}",
      fixedDelayString = "${autocompare.rotinas.verificacao:PT1H}")
  public void verificar() {
    executor.executarSeVencida(FipeRotina.NOME, FipeRotina.INTERVALO, fipe::atualizarVencidos);
    executor.executarSeVencida(
        MonitoramentoRotina.NOME, MonitoramentoRotina.INTERVALO, monitoramento::verificarTodos);
  }
}
