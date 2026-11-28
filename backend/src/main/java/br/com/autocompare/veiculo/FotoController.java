package br.com.autocompare.veiculo;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class FotoController {

  private final FotoService servico;

  @GetMapping("/veiculos/{id}/fotos")
  public List<FotoResposta> listar(@PathVariable UUID id) {
    return servico.listar(id);
  }

  @PostMapping(path = "/veiculos/{id}/fotos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  public List<FotoResposta> enviar(
      @PathVariable UUID id, @RequestParam("arquivos") List<MultipartFile> arquivos) {
    return servico.enviar(id, arquivos);
  }

  @DeleteMapping("/veiculos/{id}/fotos/{fotoId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void remover(@PathVariable UUID id, @PathVariable UUID fotoId) {
    servico.remover(id, fotoId);
  }

  @GetMapping("/fotos/{fotoId}")
  public ResponseEntity<byte[]> arquivo(@PathVariable UUID fotoId) {
    FotoService.FotoArquivo foto = servico.arquivo(fotoId);
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(foto.tipoConteudo()))
        .cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS).cachePrivate())
        .body(foto.bytes());
  }
}
