package br.com.autocompare.comum;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

/** Resposta paginada: {@code {"itens": [...], "pagina": 0, "tamanho": 20, "total": 57}}. */
public record Pagina<T>(List<T> itens, int pagina, int tamanho, long total) {

  public static <E, T> Pagina<T> de(Page<E> pagina, Function<E, T> conversor) {
    return new Pagina<>(
        pagina.getContent().stream().map(conversor).toList(),
        pagina.getNumber(),
        pagina.getSize(),
        pagina.getTotalElements());
  }
}
