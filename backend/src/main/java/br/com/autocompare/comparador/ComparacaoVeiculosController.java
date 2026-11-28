package br.com.autocompare.comparador;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/comparacoes-veiculos")
@RequiredArgsConstructor
public class ComparacaoVeiculosController {

  private final ComparacaoVeiculosService servico;

  @GetMapping
  public List<ComparacaoVeiculosService.Resumo> listar() {
    return servico.listar();
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public ComparacaoVeiculosService.Resposta salvar(
      @Valid @RequestBody ComparadorRequisicoes.Salvar corpo) {
    return servico.salvar(corpo);
  }

  @GetMapping("/{id}")
  public ComparacaoVeiculosService.Resposta buscar(@PathVariable UUID id) {
    return servico.buscar(id);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void excluir(@PathVariable UUID id) {
    servico.excluir(id);
  }
}
