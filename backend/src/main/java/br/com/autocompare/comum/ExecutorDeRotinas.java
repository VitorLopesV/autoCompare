package br.com.autocompare.comum;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Roda uma rotina só quando já passou o intervalo desde a última execução. A última execução fica
 * no banco: como o back-end só funciona ligado, ao ligar a rotina vencida roda logo em seguida.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ExecutorDeRotinas {

  private final ExecucaoRotinaRepository execucoes;

  /**
   * @return {@code true} se a rotina rodou; {@code false} se ainda não venceu ou se falhou (a falha
   *     não marca a rotina como executada, então ela é tentada de novo na próxima verificação)
   */
  public boolean executarSeVencida(String nome, Duration intervalo, Runnable tarefa) {
    OffsetDateTime agora = OffsetDateTime.now();
    Optional<ExecucaoRotina> ultima = execucoes.findById(nome);
    if (ultima.isPresent() && ultima.get().getUltimaExecucao().plus(intervalo).isAfter(agora)) {
      return false;
    }
    try {
      tarefa.run();
    } catch (RuntimeException e) {
      log.warn("Rotina '{}' não concluiu: {}", nome, e.getMessage());
      return false;
    }
    ExecucaoRotina registro = ultima.orElseGet(() -> new ExecucaoRotina(nome, agora));
    registro.setUltimaExecucao(agora);
    registro.setAtualizadoEm(agora);
    execucoes.save(registro);
    return true;
  }
}
