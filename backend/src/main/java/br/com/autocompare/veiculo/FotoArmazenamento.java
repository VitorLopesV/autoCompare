package br.com.autocompare.veiculo;

import br.com.autocompare.comum.NaoEncontradoException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Grava e lê os arquivos de foto no disco, na pasta {@code FOTOS_DIR}. */
@Component
public class FotoArmazenamento {

  private final Path raiz;

  public FotoArmazenamento(@Value("${autocompare.fotos.dir}") String pasta) {
    this.raiz = Path.of(pasta).toAbsolutePath().normalize();
  }

  /** Grava os bytes com um nome novo e devolve o nome do arquivo. */
  public String gravar(byte[] bytes, String extensao) {
    String arquivo = UUID.randomUUID() + "." + extensao;
    try {
      Files.createDirectories(raiz);
      Files.write(raiz.resolve(arquivo), bytes);
    } catch (IOException e) {
      throw new UncheckedIOException("Não foi possível gravar a foto no disco.", e);
    }
    return arquivo;
  }

  public byte[] ler(String arquivo) {
    try {
      return Files.readAllBytes(resolver(arquivo));
    } catch (IOException e) {
      throw new NaoEncontradoException("O arquivo da foto não foi encontrado no disco.");
    }
  }

  public void apagar(String arquivo) {
    try {
      Files.deleteIfExists(resolver(arquivo));
    } catch (IOException e) {
      // Foto órfã no disco não afeta o cadastro; não vale quebrar a operação.
    }
  }

  private Path resolver(String arquivo) {
    Path caminho = raiz.resolve(arquivo).normalize();
    if (!caminho.startsWith(raiz)) {
      throw new NaoEncontradoException("Arquivo inválido.");
    }
    return caminho;
  }
}
