package br.com.autocompare.importacao;

import br.com.autocompare.veiculo.Cambio;
import br.com.autocompare.veiculo.Combustivel;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Dados extraídos de um anúncio, sem validar nem salvar. O que não foi encontrado fica {@code
 * null}: o sistema não inventa dados.
 */
public record Rascunho(
    String marca,
    String modelo,
    String versao,
    Integer ano,
    Cambio cambio,
    Combustivel combustivel,
    Integer quilometragem,
    String cor,
    BigDecimal valorAnunciado,
    String vendedor,
    String linkAnuncio,
    String localizacao) {

  /** Campos obrigatórios do cadastro (nome público → rótulo para o aviso). */
  static final Map<String, String> OBRIGATORIOS =
      Map.of(
          "marca", "marca",
          "modelo", "modelo",
          "ano", "ano",
          "cambio", "câmbio",
          "combustivel", "combustível",
          "quilometragem", "quilometragem",
          "cor", "cor",
          "valorAnunciado", "valor anunciado",
          "vendedor", "vendedor ou empresa");

  /** Monta o rascunho a partir dos campos lidos da página. */
  @SuppressWarnings("unchecked")
  static Rascunho de(Map<String, Object> m, String link) {
    return new Rascunho(
        (String) m.get("marca"),
        (String) m.get("modelo"),
        (String) m.get("versao"),
        (Integer) m.get("ano"),
        (Cambio) m.get("cambio"),
        (Combustivel) m.get("combustivel"),
        (Integer) m.get("quilometragem"),
        (String) m.get("cor"),
        (BigDecimal) m.get("valorAnunciado"),
        (String) m.get("vendedor"),
        link,
        (String) m.get("localizacao"));
  }

  /** Nomes dos campos que a extração encontrou (o link não conta: vem do usuário). */
  public List<String> camposEncontrados() {
    List<String> campos = new ArrayList<>();
    if (marca != null) campos.add("marca");
    if (modelo != null) campos.add("modelo");
    if (versao != null) campos.add("versao");
    if (ano != null) campos.add("ano");
    if (cambio != null) campos.add("cambio");
    if (combustivel != null) campos.add("combustivel");
    if (quilometragem != null) campos.add("quilometragem");
    if (cor != null) campos.add("cor");
    if (valorAnunciado != null) campos.add("valorAnunciado");
    if (vendedor != null) campos.add("vendedor");
    if (localizacao != null) campos.add("localizacao");
    return campos;
  }

  /** Rótulos dos campos obrigatórios que a extração não achou. */
  public List<String> obrigatoriosAusentes() {
    List<String> achados = camposEncontrados();
    List<String> ausentes = new ArrayList<>();
    for (String campo :
        List.of(
            "marca",
            "modelo",
            "ano",
            "cambio",
            "combustivel",
            "quilometragem",
            "cor",
            "valorAnunciado",
            "vendedor")) {
      if (!achados.contains(campo)) {
        ausentes.add(OBRIGATORIOS.get(campo));
      }
    }
    return ausentes;
  }
}
