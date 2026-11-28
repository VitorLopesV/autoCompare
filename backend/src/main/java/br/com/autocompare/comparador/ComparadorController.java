package br.com.autocompare.comparador;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/comparador")
@RequiredArgsConstructor
public class ComparadorController {

  private final ComparadorService servico;

  @PostMapping("/destaques")
  public ResultadoDestaques destaques(@Valid @RequestBody ComparadorRequisicoes.Destaques corpo) {
    return servico.destaques(corpo.veiculoIds());
  }

  @PostMapping("/pontuacao")
  public ResultadoPontuacao pontuacao(@Valid @RequestBody ComparadorRequisicoes.Pontuacao corpo) {
    return servico.pontuacao(corpo.veiculoIds(), corpo.modo(), corpo.pesos());
  }
}
