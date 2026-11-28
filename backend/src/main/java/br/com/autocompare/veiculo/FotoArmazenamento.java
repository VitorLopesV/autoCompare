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

  private static final java.util.regex.Pattern TOKEN =
      java.util.regex.Pattern.compile("[0-9a-f-]{36}\\.(jpg|png|webp)");

  /** Grava uma foto de rascunho (importação) em {@code tmp/} e devolve o token. */
  public String gravarTemporaria(byte[] bytes, String extensao) {
    String token = UUID.randomUUID() + "." + extensao;
    try {
      Path pasta = raiz.resolve("tmp");
      Files.createDirectories(pasta);
      Files.write(pasta.resolve(token), bytes);
    } catch (IOException e) {
      throw new UncheckedIOException("Não foi possível gravar a foto temporária.", e);
    }
    return token;
  }

  public byte[] lerTemporaria(String token) {
    try {
      return Files.readAllBytes(temporario(token));
    } catch (IOException e) {
      throw new NaoEncontradoException("A foto do rascunho não foi encontrada.");
    }
  }

  public void apagarTemporaria(String token) {
    try {
      Files.deleteIfExists(temporario(token));
    } catch (IOException e) {
      // ignora
    }
  }

  /**
   * Apaga as fotos de rascunho com mais de {@code idade} (importações que não foram concluídas).
   */
  public void limparTemporarias(java.time.Duration idade) {
    Path pasta = raiz.resolve("tmp");
    if (!Files.isDirectory(pasta)) {
      return;
    }
    java.time.Instant limite = java.time.Instant.now().minus(idade);
    try (java.util.stream.Stream<Path> arquivos = Files.list(pasta)) {
      arquivos.forEach(
          p -> {
            try {
              if (Files.getLastModifiedTime(p).toInstant().isBefore(limite)) {
                Files.deleteIfExists(p);
              }
            } catch (IOException e) {
              // ignora
            }
          });
    } catch (IOException e) {
      // ignora
    }
  }

  private Path temporario(String token) {
    if (token == null || !TOKEN.matcher(token).matches()) {
      throw new NaoEncontradoException("A foto do rascunho não foi encontrada.");
    }
    return raiz.resolve("tmp").resolve(token);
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
