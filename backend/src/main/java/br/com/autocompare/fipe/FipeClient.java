package br.com.autocompare.fipe;

import br.com.autocompare.veiculo.Combustivel;
import java.util.Optional;

/** Fonte de valores FIPE. Fica atrás desta interface para os testes não dependerem da internet. */
public interface FipeClient {

  /**
   * Procura o valor FIPE do veículo.
   *
   * @return o valor, ou vazio quando não há correspondência confiável (nunca estima)
   * @throws FipeIndisponivelException quando a fonte não responde
   */
  Optional<FipeConsulta> consultar(
      String marca, String modelo, String versao, int ano, Combustivel combustivel);
}
