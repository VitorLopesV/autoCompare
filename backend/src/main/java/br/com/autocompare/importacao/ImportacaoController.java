package br.com.autocompare.importacao;

import br.com.autocompare.veiculo.FotoArmazenamento;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/importacoes")
@RequiredArgsConstructor
public class ImportacaoController {

  private final ImportacaoService servico;
  private final FotoArmazenamento armazenamento;

  /** Lê o anúncio e devolve o rascunho. Falha na extração: 422 com {@code message}. */
  @PostMapping
  public ImportacaoResposta importar(@Valid @RequestBody ImportacaoRequisicao corpo) {
    return servico.importar(corpo.url());
  }

  /** Foto do rascunho (temporária até o cadastro ser concluído). */
  @GetMapping("/fotos/{token}")
  public ResponseEntity<byte[]> foto(@PathVariable String token) {
    byte[] bytes = armazenamento.lerTemporaria(token);
    String tipo =
        token.endsWith(".png")
            ? "image/png"
            : token.endsWith(".webp") ? "image/webp" : "image/jpeg";
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(tipo))
        .cacheControl(CacheControl.noStore())
        .body(bytes);
  }
}
