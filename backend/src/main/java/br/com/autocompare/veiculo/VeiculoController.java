package br.com.autocompare.veiculo;

import br.com.autocompare.comum.Pagina;
import br.com.autocompare.comum.Paginacao;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/veiculos")
@RequiredArgsConstructor
public class VeiculoController {

  private static final Map<String, String> ORDENAVEIS =
      Map.of(
          "valorAnunciado", "valorAnunciado",
          "ano", "ano",
          "quilometragem", "quilometragem",
          "criadoEm", "criadoEm");

  private final VeiculoService servico;

  @GetMapping
  public Pagina<VeiculoResposta> listar(
      @RequestParam(required = false) List<EstadoVeiculo> estado,
      @RequestParam(required = false) String marca,
      @RequestParam(required = false) String modelo,
      @RequestParam(required = false) Integer anoMin,
      @RequestParam(required = false) Integer anoMax,
      @RequestParam(required = false) BigDecimal precoMin,
      @RequestParam(required = false) BigDecimal precoMax,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(required = false) String sort) {
    VeiculoFiltro filtro =
        new VeiculoFiltro(estado, marca, modelo, anoMin, anoMax, precoMin, precoMax);
    return servico.listar(
        filtro,
        Paginacao.de(
            page,
            size,
            sort,
            ORDENAVEIS,
            Sort.by(Sort.Direction.DESC, "criadoEm").and(Sort.by("id"))));
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public VeiculoResposta criar(@Valid @RequestBody VeiculoEntrada entrada) {
    return servico.criar(entrada);
  }

  @GetMapping("/{id}")
  public VeiculoResposta buscar(@PathVariable UUID id) {
    return servico.buscar(id);
  }

  @PutMapping("/{id}")
  public VeiculoResposta editar(@PathVariable UUID id, @Valid @RequestBody VeiculoEntrada entrada) {
    return servico.editar(id, entrada);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void excluir(@PathVariable UUID id) {
    servico.excluir(id);
  }

  @PatchMapping("/{id}/estado")
  public VeiculoResposta trocarEstado(
      @PathVariable UUID id, @Valid @RequestBody EstadoRequisicao corpo) {
    return servico.trocarEstado(id, corpo.estado());
  }
}
