package br.com.autocompare.historico;

import br.com.autocompare.comum.NaoEncontradoException;
import br.com.autocompare.comum.Pagina;
import br.com.autocompare.comum.RequisicaoInvalidaException;
import br.com.autocompare.veiculo.VeiculoRepository;
import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class HistoricoController {

  private final HistoricoService servico;
  private final VeiculoRepository veiculos;

  /** Histórico geral: mais recente primeiro. Filtros combináveis por origem, data e veículo. */
  @GetMapping("/historico")
  public Pagina<EventoResposta> geral(
      @RequestParam(required = false) OrigemAlteracao origem,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate,
      @RequestParam(required = false) UUID veiculoId,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    if (de != null && ate != null && de.isAfter(ate)) {
      throw new RequisicaoInvalidaException("A data inicial deve ser anterior à data final.");
    }
    return servico.listar(origem, de, ate, veiculoId, pagina(page, size));
  }

  /** Histórico individual de um veículo. */
  @GetMapping("/veiculos/{id}/historico")
  public Pagina<EventoResposta> individual(
      @PathVariable UUID id,
      @RequestParam(required = false) OrigemAlteracao origem,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    if (!veiculos.existsById(id)) {
      throw new NaoEncontradoException("Veículo não encontrado.");
    }
    return servico.listar(origem, null, null, id, pagina(page, size));
  }

  private static PageRequest pagina(int page, int size) {
    if (page < 0 || size < 1 || size > 100) {
      throw new RequisicaoInvalidaException("Página inválida: use page >= 0 e size de 1 a 100.");
    }
    return PageRequest.of(
        page, size, Sort.by(Sort.Direction.DESC, "ocorridoEm").and(Sort.by("id")));
  }
}
