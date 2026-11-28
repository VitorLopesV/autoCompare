package br.com.autocompare.financeiro;

import br.com.autocompare.comum.Pagina;
import br.com.autocompare.comum.Paginacao;
import jakarta.validation.Valid;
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
@RequestMapping("/api/registros-financeiros")
@RequiredArgsConstructor
public class RegistroFinanceiroController {

  private static final Map<String, String> ORDENAVEIS =
      Map.of(
          "criadoEm", "criadoEm",
          "valorVeiculo", "valorVeiculo",
          "valorEntrada", "valorEntrada",
          "quantidadeParcelas", "quantidadeParcelas");

  private final RegistroFinanceiroService servico;

  /** Lista única de simulações e propostas; padrão: mais recente primeiro. */
  @GetMapping
  public Pagina<RegistroResposta> listar(
      @RequestParam(required = false) TipoRegistro tipo,
      @RequestParam(required = false) UUID instituicaoId,
      @RequestParam(required = false) StatusProposta status,
      @RequestParam(required = false) UUID veiculoId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(required = false) String sort) {
    return servico.listar(
        tipo,
        instituicaoId,
        status,
        veiculoId,
        Paginacao.de(
            page,
            size,
            sort,
            ORDENAVEIS,
            Sort.by(Sort.Direction.DESC, "criadoEm").and(Sort.by("id"))));
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public RegistroResposta criar(@RequestBody RegistroEntrada entrada) {
    return servico.criar(entrada);
  }

  @GetMapping("/{id}")
  public RegistroResposta buscar(@PathVariable UUID id) {
    return servico.buscar(id);
  }

  @PutMapping("/{id}")
  public RegistroResposta editar(@PathVariable UUID id, @RequestBody RegistroEntrada entrada) {
    return servico.editar(id, entrada);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void excluir(@PathVariable UUID id) {
    servico.excluir(id);
  }

  @PostMapping("/{id}/duplicar")
  @ResponseStatus(HttpStatus.CREATED)
  public RegistroResposta duplicar(@PathVariable UUID id) {
    return servico.duplicar(id);
  }

  @PatchMapping("/{id}/status")
  public RegistroResposta trocarStatus(
      @PathVariable UUID id, @Valid @RequestBody StatusRequisicao corpo) {
    return servico.trocarStatus(id, corpo.status());
  }

  @PutMapping("/{id}/veiculo")
  public RegistroResposta vincularVeiculo(
      @PathVariable UUID id, @RequestBody VinculoRequisicao corpo) {
    return servico.vincularVeiculo(id, corpo.veiculoId());
  }
}
