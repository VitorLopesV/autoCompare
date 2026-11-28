package br.com.autocompare.financeiro;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/instituicoes")
@RequiredArgsConstructor
public class InstituicaoController {

  private final InstituicaoService servico;

  @GetMapping
  public List<InstituicaoResposta> listar() {
    return servico.listar();
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public InstituicaoResposta criar(@Valid @RequestBody InstituicaoEntrada entrada) {
    return servico.criar(entrada);
  }

  @GetMapping("/{id}")
  public InstituicaoResposta buscar(@PathVariable UUID id) {
    return servico.buscar(id);
  }

  @PutMapping("/{id}")
  public InstituicaoResposta editar(
      @PathVariable UUID id, @Valid @RequestBody InstituicaoEntrada entrada) {
    return servico.editar(id, entrada);
  }
}
