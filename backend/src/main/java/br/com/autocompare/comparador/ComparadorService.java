package br.com.autocompare.comparador;

import br.com.autocompare.comum.RequisicaoInvalidaException;
import br.com.autocompare.veiculo.VeiculoService;
import java.math.BigDecimal;
import java.time.Year;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Carrega os veículos (somente leitura) e aplica as regras puras do Comparador. */
@Service
@RequiredArgsConstructor
public class ComparadorService {

  private final VeiculoService veiculos;

  @Transactional(readOnly = true)
  public ResultadoDestaques destaques(List<UUID> veiculoIds) {
    return Destacador.comparar(carregar(veiculoIds));
  }

  @Transactional(readOnly = true)
  public ResultadoPontuacao pontuacao(
      List<UUID> veiculoIds, ModoPontuacao modo, Map<String, BigDecimal> pesos) {
    ModoPontuacao modoUsado = modo == null ? ModoPontuacao.PADRAO : modo;
    Map<Criterio, BigDecimal> usados =
        modoUsado == ModoPontuacao.PADRAO ? Pontuador.pesosPadrao() : pesosPersonalizados(pesos);
    return Pontuador.pontuar(carregar(veiculoIds), modoUsado, usados, Year.now().getValue());
  }

  private List<DadosVeiculo> carregar(List<UUID> ids) {
    Set<UUID> vistos = new HashSet<>();
    for (UUID id : ids) {
      if (!vistos.add(id)) {
        throw new RequisicaoInvalidaException(
            "Há campos inválidos.",
            Map.of("veiculoIds", "O mesmo veículo não pode ser comparado duas vezes."));
      }
    }
    // buscar() falha com 404 se o veículo não existe; nada é alterado.
    return ids.stream().map(id -> DadosVeiculo.de(veiculos.buscar(id))).toList();
  }

  private static Map<Criterio, BigDecimal> pesosPersonalizados(Map<String, BigDecimal> pesos) {
    if (pesos == null || pesos.isEmpty()) {
      throw new RequisicaoInvalidaException(
          "Há campos inválidos.", Map.of("pesos", "Informe os pesos da pontuação personalizada."));
    }
    Map<Criterio, BigDecimal> convertidos = new EnumMap<>(Criterio.class);
    for (Map.Entry<String, BigDecimal> e : pesos.entrySet()) {
      Criterio c;
      try {
        c = Criterio.valueOf(e.getKey());
      } catch (IllegalArgumentException ex) {
        throw new RequisicaoInvalidaException(
            "Há campos inválidos.", Map.of("pesos", "Critério desconhecido: " + e.getKey()));
      }
      convertidos.put(c, e.getValue());
    }
    try {
      return Pontuador.normalizar(convertidos);
    } catch (IllegalArgumentException ex) {
      throw new RequisicaoInvalidaException(
          "Há campos inválidos.", Map.of("pesos", ex.getMessage()));
    }
  }
}
