package br.com.autocompare.comparador;

import br.com.autocompare.comparador.ResultadoDestaques.Categoria;
import br.com.autocompare.comparador.ResultadoDestaques.Celula;
import br.com.autocompare.comparador.ResultadoDestaques.Destaque;
import br.com.autocompare.comparador.ResultadoDestaques.Linha;
import br.com.autocompare.comparador.ResultadoDestaques.VeiculoResumo;
import br.com.autocompare.veiculo.HistoricoAcidentes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

/**
 * Comparação com destaques (tipo 1). Sem dependência do Spring. Só participam do destaque os
 * veículos com o dado informado, e só há destaque com 2 ou mais veículos comparáveis no critério:
 * informação ausente nunca é vantagem nem desvantagem.
 */
public final class Destacador {

  private Destacador() {}

  public static ResultadoDestaques comparar(List<DadosVeiculo> veiculos) {
    List<VeiculoResumo> resumos =
        veiculos.stream().map(v -> new VeiculoResumo(v.id(), v.descricao())).toList();
    return new ResultadoDestaques(resumos, categorias(veiculos), destaques(veiculos));
  }

  // ---------- destaques ----------

  static List<Destaque> destaques(List<DadosVeiculo> vs) {
    List<Destaque> d = new ArrayList<>();
    menor(d, vs, "MENOR_VALOR_ANUNCIADO", "Menor preço anunciado", DadosVeiculo::valorAnunciado);
    menor(d, vs, "MENOR_QUILOMETRAGEM", "Menor quilometragem", DadosVeiculo::quilometragem);
    maior(d, vs, "ANO_MAIS_RECENTE", "Ano mais recente", DadosVeiculo::ano);
    // Enums declarados do melhor (primeiro) para o pior (último).
    menor(
        d,
        vs,
        "MELHOR_ESTADO_CONSERVACAO",
        "Melhor estado de conservação",
        v -> v.estadoConservacao() == null ? null : v.estadoConservacao().ordinal());
    menor(
        d,
        vs,
        "MANUTENCAO_MAIS_COMPLETA",
        "Histórico de manutenção mais completo",
        v -> v.historicoManutencao() == null ? null : v.historicoManutencao().ordinal());
    ausenciaDeAcidentes(d, vs);
    return d;
  }

  private static <T extends Comparable<T>> void menor(
      List<Destaque> saida,
      List<DadosVeiculo> vs,
      String chave,
      String rotulo,
      Function<DadosVeiculo, T> campo) {
    melhor(saida, vs, chave, rotulo, campo, Comparator.naturalOrder());
  }

  private static <T extends Comparable<T>> void maior(
      List<Destaque> saida,
      List<DadosVeiculo> vs,
      String chave,
      String rotulo,
      Function<DadosVeiculo, T> campo) {
    melhor(saida, vs, chave, rotulo, campo, Comparator.reverseOrder());
  }

  private static <T extends Comparable<T>> void melhor(
      List<Destaque> saida,
      List<DadosVeiculo> vs,
      String chave,
      String rotulo,
      Function<DadosVeiculo, T> campo,
      Comparator<T> ordem) {
    List<DadosVeiculo> comparaveis = vs.stream().filter(v -> campo.apply(v) != null).toList();
    if (comparaveis.size() < 2) {
      return;
    }
    T melhor = comparaveis.stream().map(campo).min(ordem).orElseThrow();
    List<java.util.UUID> ids =
        comparaveis.stream()
            .filter(v -> ordem.compare(campo.apply(v), melhor) == 0)
            .map(DadosVeiculo::id)
            .toList();
    saida.add(new Destaque(chave, rotulo, ids));
  }

  /** Destaca quem tem "sem acidentes registrados", se ao menos 2 informaram o histórico. */
  private static void ausenciaDeAcidentes(List<Destaque> saida, List<DadosVeiculo> vs) {
    List<DadosVeiculo> comparaveis =
        vs.stream().filter(v -> v.historicoAcidentes() != null).toList();
    if (comparaveis.size() < 2) {
      return;
    }
    List<java.util.UUID> ids =
        comparaveis.stream()
            .filter(v -> v.historicoAcidentes() == HistoricoAcidentes.SEM_ACIDENTES)
            .map(DadosVeiculo::id)
            .toList();
    if (!ids.isEmpty()) {
      saida.add(new Destaque("SEM_ACIDENTES", "Sem acidentes registrados", ids));
    }
  }

  // ---------- critérios por categoria (seção 5.3) ----------

  private static List<Categoria> categorias(List<DadosVeiculo> vs) {
    return List.of(
        new Categoria(
            "Identificação",
            List.of(
                linha(vs, "marca", "Marca", DadosVeiculo::marca),
                linha(vs, "modelo", "Modelo", DadosVeiculo::modelo),
                linha(vs, "ano", "Ano", DadosVeiculo::ano),
                linha(vs, "cor", "Cor", DadosVeiculo::cor))),
        new Categoria(
            "Características",
            List.of(
                linha(vs, "cambio", "Câmbio", v -> nome(v.cambio())),
                linha(vs, "combustivel", "Combustível", v -> nome(v.combustivel())))),
        new Categoria(
            "Uso",
            List.of(linha(vs, "quilometragem", "Quilometragem", DadosVeiculo::quilometragem))),
        new Categoria(
            "Preço",
            List.of(
                linha(vs, "valorAnunciado", "Valor anunciado", DadosVeiculo::valorAnunciado),
                linha(vs, "valorDesejado", "Valor desejado", DadosVeiculo::valorDesejado))),
        new Categoria(
            "Referência de mercado",
            List.of(
                linha(vs, "fipeValor", "Valor FIPE", DadosVeiculo::fipeValor),
                linha(
                    vs,
                    "fipeDiferencaPercentual",
                    "Diferença para a FIPE (%)",
                    DadosVeiculo::fipeDiferencaPercentual))),
        new Categoria(
            "Conservação",
            List.of(
                linha(
                    vs,
                    "estadoConservacao",
                    "Estado de conservação",
                    v -> nome(v.estadoConservacao())))),
        new Categoria(
            "Histórico",
            List.of(
                linha(vs, "historicoManutencao", "Manutenção", v -> nome(v.historicoManutencao())),
                linha(vs, "historicoAcidentes", "Acidentes", v -> nome(v.historicoAcidentes())))),
        new Categoria(
            "Procedência",
            List.of(
                linha(
                    vs,
                    "quantidadeProprietarios",
                    "Quantidade de proprietários",
                    DadosVeiculo::quantidadeProprietarios))),
        new Categoria(
            "Documentação",
            List.of(linha(vs, "documentacao", "Situação documental", v -> nome(v.documentacao())))),
        new Categoria(
            "Observações",
            List.of(
                linha(vs, "observacoes", "Informações adicionais", DadosVeiculo::observacoes))));
  }

  private static String nome(Enum<?> e) {
    return e == null ? null : e.name();
  }

  private static Linha linha(
      List<DadosVeiculo> vs, String chave, String rotulo, Function<DadosVeiculo, Object> campo) {
    return new Linha(
        chave, rotulo, vs.stream().map(v -> new Celula(v.id(), campo.apply(v))).toList());
  }
}
