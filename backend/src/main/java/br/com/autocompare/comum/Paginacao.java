package br.com.autocompare.comum;

import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Monta o {@link Pageable} a partir de {@code page}, {@code size} e {@code sort=campo,asc|desc}.
 */
public final class Paginacao {

  public static final int TAMANHO_MAXIMO = 100;

  private Paginacao() {}

  /**
   * @param permitidos nome público do campo de ordenação → propriedade da entidade
   */
  public static Pageable de(
      int page, int size, String sort, Map<String, String> permitidos, Sort padrao) {
    if (page < 0) {
      throw new RequisicaoInvalidaException("A página não pode ser negativa.");
    }
    if (size < 1 || size > TAMANHO_MAXIMO) {
      throw new RequisicaoInvalidaException("O tamanho da página deve ficar entre 1 e 100.");
    }
    Sort ordem = padrao;
    if (sort != null && !sort.isBlank()) {
      String[] partes = sort.split(",");
      String propriedade = permitidos.get(partes[0].trim());
      if (propriedade == null) {
        throw new RequisicaoInvalidaException(
            "Ordenação inválida. Use um destes campos: " + String.join(", ", permitidos.keySet()));
      }
      boolean decrescente = partes.length > 1 && partes[1].trim().equalsIgnoreCase("desc");
      ordem = Sort.by(decrescente ? Sort.Direction.DESC : Sort.Direction.ASC, propriedade);
      // Desempate estável para a paginação não repetir itens.
      ordem = ordem.and(Sort.by(Sort.Direction.ASC, "id"));
    }
    return PageRequest.of(page, size, ordem);
  }
}
