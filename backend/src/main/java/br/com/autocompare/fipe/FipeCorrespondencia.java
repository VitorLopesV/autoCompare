package br.com.autocompare.fipe;

import br.com.autocompare.veiculo.Combustivel;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Regras para achar, entre as listas da FIPE, a marca, o modelo e o ano-modelo do veículo. Só
 * aceita correspondência única: na dúvida, devolve vazio (o veículo fica "FIPE indisponível").
 */
public final class FipeCorrespondencia {

  private static final String[] MESES = {
    "janeiro",
    "fevereiro",
    "marco",
    "abril",
    "maio",
    "junho",
    "julho",
    "agosto",
    "setembro",
    "outubro",
    "novembro",
    "dezembro"
  };

  private FipeCorrespondencia() {}

  /** Minúsculas, sem acento e só letras/números separados por espaço. */
  static String normalizar(String texto) {
    if (texto == null) {
      return "";
    }
    String semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
    return semAcento.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
  }

  private static Set<String> palavras(String texto) {
    String n = normalizar(texto);
    return n.isEmpty() ? Set.of() : new HashSet<>(Arrays.asList(n.split(" ")));
  }

  /** A marca da FIPE (ex.: "VW - VolksWagen") contém todas as palavras da marca do veículo. */
  public static Optional<FipeItem> escolherMarca(List<FipeItem> marcas, String marca) {
    Set<String> procuradas = palavras(marca);
    if (procuradas.isEmpty()) {
      return Optional.empty();
    }
    List<FipeItem> iguais =
        marcas.stream().filter(m -> normalizar(m.name()).equals(normalizar(marca))).toList();
    if (iguais.size() == 1) {
      return Optional.of(iguais.get(0));
    }
    List<FipeItem> candidatas =
        marcas.stream().filter(m -> palavras(m.name()).containsAll(procuradas)).toList();
    return candidatas.size() == 1 ? Optional.of(candidatas.get(0)) : Optional.empty();
  }

  /**
   * O modelo da FIPE precisa conter todas as palavras de modelo e versão. Entre os que servem, vale
   * o de nome mais curto, desde que seja único.
   */
  public static Optional<FipeItem> escolherModelo(
      List<FipeItem> modelos, String modelo, String versao) {
    Set<String> procuradas = palavras(modelo + " " + (versao == null ? "" : versao));
    if (palavras(modelo).isEmpty()) {
      return Optional.empty();
    }
    FipeItem melhor = null;
    int menorExcesso = Integer.MAX_VALUE;
    boolean empate = false;
    for (FipeItem item : modelos) {
      Set<String> doItem = palavras(item.name());
      if (!doItem.containsAll(procuradas)) {
        continue;
      }
      int excesso = doItem.size() - procuradas.size();
      if (excesso < menorExcesso) {
        melhor = item;
        menorExcesso = excesso;
        empate = false;
      } else if (excesso == menorExcesso) {
        empate = true;
      }
    }
    return melhor == null || empate ? Optional.empty() : Optional.of(melhor);
  }

  /**
   * Escolhe o item do ano-modelo; se houver vários combustíveis no mesmo ano, decide pelo
   * combustível.
   */
  public static Optional<FipeItem> escolherAno(
      List<FipeItem> anos, int ano, Combustivel combustivel) {
    List<FipeItem> doAno =
        anos.stream().filter(a -> a.code() != null && a.code().startsWith(ano + "-")).toList();
    if (doAno.size() <= 1) {
      return doAno.stream().findFirst();
    }
    String palavra = palavraDoCombustivel(combustivel);
    List<FipeItem> certos =
        doAno.stream().filter(a -> normalizar(a.name()).contains(palavra)).toList();
    return certos.size() == 1 ? Optional.of(certos.get(0)) : Optional.empty();
  }

  private static String palavraDoCombustivel(Combustivel c) {
    return switch (c) {
      case GASOLINA -> "gasolina";
      case ETANOL -> "alcool";
      case FLEX -> "flex";
      case DIESEL -> "diesel";
      case ELETRICO -> "eletrico";
      case HIBRIDO -> "hibrido";
      case GNV -> "gas";
    };
  }

  /** "R$ 124.200,00" → 124200.00 */
  public static BigDecimal valor(String preco) {
    String limpo = preco.replace("R$", "").replace(".", "").replace(",", ".").trim();
    return new BigDecimal(limpo).setScale(2, java.math.RoundingMode.UNNECESSARY);
  }

  /** "novembro de 2026" → "2026-11" (null se não reconhecer). */
  public static String mesReferencia(String texto) {
    if (texto == null) {
      return null;
    }
    String[] partes = normalizar(texto).split(" ");
    if (partes.length < 2) {
      return null;
    }
    String ano = partes[partes.length - 1];
    for (int i = 0; i < MESES.length; i++) {
      if (MESES[i].equals(partes[0]) && ano.matches("\\d{4}")) {
        return "%s-%02d".formatted(ano, i + 1);
      }
    }
    return null;
  }
}
