package br.com.autocompare.importacao;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;

/** Garante um intervalo mínimo entre requisições ao mesmo site, para não sobrecarregá-lo. */
public class LimitadorDeRequisicoes {

  private final ConcurrentHashMap<String, Long> ultima = new ConcurrentHashMap<>();
  private final Duration intervalo;

  public LimitadorDeRequisicoes(Duration intervalo) {
    this.intervalo = intervalo;
  }

  public void aguardar(String host) {
    long espera;
    synchronized (this) {
      long agora = System.currentTimeMillis();
      long proxima = ultima.getOrDefault(host, 0L) + intervalo.toMillis();
      espera = Math.max(0, proxima - agora);
      ultima.put(host, agora + espera);
    }
    if (espera > 0) {
      try {
        Thread.sleep(espera);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    }
  }
}
