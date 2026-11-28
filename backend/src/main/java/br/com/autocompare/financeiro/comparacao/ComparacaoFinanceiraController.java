package br.com.autocompare.financeiro.comparacao;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/comparacoes-financeiras")
@RequiredArgsConstructor
public class ComparacaoFinanceiraController {

  private final ComparacaoFinanceiraService servico;

  @PostMapping("/calcular")
  public ResultadoComparacao calcular(@Valid @RequestBody ComparacaoRequisicao corpo) {
    return servico.calcular(corpo.registroIds());
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public ComparacaoFinanceiraResposta salvar(@Valid @RequestBody SalvarComparacaoRequisicao corpo) {
    return servico.salvar(corpo.nome(), corpo.registroIds());
  }

  @GetMapping
  public List<ComparacaoFinanceiraResumo> listar() {
    return servico.listar();
  }

  @GetMapping("/{id}")
  public ComparacaoFinanceiraResposta buscar(@PathVariable UUID id) {
    return servico.buscar(id);
  }
}
