package br.com.autocompare.veiculo;

import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

/** Filtros combináveis da listagem de veículos. */
public record VeiculoFiltro(
    List<EstadoVeiculo> estados,
    String marca,
    String modelo,
    Integer anoMin,
    Integer anoMax,
    BigDecimal precoMin,
    BigDecimal precoMax) {

  public Specification<Veiculo> comoSpecification() {
    return (root, query, cb) -> {
      List<Predicate> p = new ArrayList<>();
      if (estados != null && !estados.isEmpty()) {
        p.add(root.get("estado").in(estados));
      }
      if (marca != null && !marca.isBlank()) {
        p.add(contem(cb, root.get("marca"), marca));
      }
      if (modelo != null && !modelo.isBlank()) {
        p.add(contem(cb, root.get("modelo"), modelo));
      }
      if (anoMin != null) {
        p.add(cb.greaterThanOrEqualTo(root.get("ano"), anoMin));
      }
      if (anoMax != null) {
        p.add(cb.lessThanOrEqualTo(root.get("ano"), anoMax));
      }
      if (precoMin != null) {
        p.add(cb.greaterThanOrEqualTo(root.get("valorAnunciado"), precoMin));
      }
      if (precoMax != null) {
        p.add(cb.lessThanOrEqualTo(root.get("valorAnunciado"), precoMax));
      }
      return cb.and(p.toArray(new Predicate[0]));
    };
  }

  private static Predicate contem(
      jakarta.persistence.criteria.CriteriaBuilder cb,
      jakarta.persistence.criteria.Expression<String> campo,
      String texto) {
    String padrao =
        "%"
            + texto
                .trim()
                .toLowerCase()
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_")
            + "%";
    return cb.like(cb.lower(campo), padrao, '\\');
  }
}
