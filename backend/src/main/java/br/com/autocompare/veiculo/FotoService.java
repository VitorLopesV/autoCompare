package br.com.autocompare.veiculo;

import br.com.autocompare.comum.NaoEncontradoException;
import br.com.autocompare.comum.OrigemDado;
import br.com.autocompare.comum.RequisicaoInvalidaException;
import br.com.autocompare.historico.HistoricoService;
import br.com.autocompare.historico.OrigemAlteracao;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class FotoService {

  public static final long TAMANHO_MAXIMO = 10L * 1024 * 1024;

  private final FotoRepository fotos;
  private final VeiculoRepository veiculos;
  private final FotoArmazenamento armazenamento;
  private final HistoricoService historico;

  public record FotoArquivo(String tipoConteudo, byte[] bytes) {}

  @Transactional(readOnly = true)
  public List<FotoResposta> listar(UUID veiculoId) {
    exigirVeiculo(veiculoId);
    return fotos.findByVeiculoIdOrderByOrdemAscCriadoEmAsc(veiculoId).stream()
        .map(FotoResposta::de)
        .toList();
  }

  /** Envia várias fotos: se alguma for inválida, nenhuma é gravada. */
  @Transactional
  public List<FotoResposta> enviar(UUID veiculoId, List<MultipartFile> arquivos) {
    Veiculo veiculo = exigirVeiculo(veiculoId);
    if (arquivos == null || arquivos.isEmpty()) {
      throw new RequisicaoInvalidaException("Envie pelo menos uma foto.");
    }
    List<byte[]> conteudos = new ArrayList<>();
    for (MultipartFile arquivo : arquivos) {
      try {
        conteudos.add(arquivo.getBytes());
      } catch (IOException e) {
        throw new RequisicaoInvalidaException("Não foi possível ler a foto enviada.");
      }
      validar(arquivo.getOriginalFilename(), conteudos.get(conteudos.size() - 1));
    }
    List<FotoResposta> resposta = new ArrayList<>();
    for (int i = 0; i < arquivos.size(); i++) {
      resposta.add(
          FotoResposta.de(
              gravar(
                  veiculo,
                  arquivos.get(i).getOriginalFilename(),
                  conteudos.get(i),
                  OrigemDado.USUARIO)));
    }
    return resposta;
  }

  /** Grava uma foto a partir dos bytes (usado também pela importação por link). */
  @Transactional
  public Foto adicionar(Veiculo veiculo, String nomeOriginal, byte[] bytes, OrigemDado origem) {
    validar(nomeOriginal, bytes);
    return gravar(veiculo, nomeOriginal, bytes, origem);
  }

  /** Passa para o veículo as fotos de um rascunho de importação (origem automática). */
  @Transactional
  public void adotarImportadas(Veiculo veiculo, List<String> tokens) {
    if (tokens == null) {
      return;
    }
    int numero = 1;
    for (String token : tokens) {
      byte[] bytes;
      try {
        bytes = armazenamento.lerTemporaria(token);
      } catch (NaoEncontradoException e) {
        continue; // foto de rascunho expirada: o cadastro segue sem ela
      }
      String extensao = token.substring(token.lastIndexOf('.') + 1);
      adicionar(veiculo, "anuncio-" + numero++ + "." + extensao, bytes, OrigemDado.AUTOMATICO);
      armazenamento.apagarTemporaria(token);
    }
  }

  @Transactional
  public void remover(UUID veiculoId, UUID fotoId) {
    Veiculo veiculo = exigirVeiculo(veiculoId);
    Foto foto =
        fotos
            .findById(fotoId)
            .filter(f -> f.getVeiculoId().equals(veiculoId))
            .orElseThrow(() -> new NaoEncontradoException("Foto não encontrada."));
    fotos.delete(foto);
    armazenamento.apagar(foto.getArquivo());
    historico.registrar(veiculo, "Fotos", foto.getNomeOriginal(), null, OrigemAlteracao.MANUAL);
  }

  @Transactional(readOnly = true)
  public FotoArquivo arquivo(UUID fotoId) {
    Foto foto =
        fotos
            .findById(fotoId)
            .orElseThrow(() -> new NaoEncontradoException("Foto não encontrada."));
    return new FotoArquivo(foto.getTipoConteudo(), armazenamento.ler(foto.getArquivo()));
  }

  private Foto gravar(Veiculo veiculo, String nomeOriginal, byte[] bytes, OrigemDado origem) {
    String tipo = detectarTipo(bytes);
    Foto foto = new Foto();
    foto.setVeiculoId(veiculo.getId());
    foto.setNomeOriginal(nomeLimpo(nomeOriginal));
    foto.setTipoConteudo(tipo);
    foto.setTamanhoBytes((long) bytes.length);
    foto.setArquivo(armazenamento.gravar(bytes, extensao(tipo)));
    foto.setOrdem(fotos.findByVeiculoIdOrderByOrdemAscCriadoEmAsc(veiculo.getId()).size());
    foto.setOrigem(origem);
    foto = fotos.save(foto);
    historico.registrar(
        veiculo,
        "Fotos",
        null,
        foto.getNomeOriginal(),
        origem == OrigemDado.AUTOMATICO ? OrigemAlteracao.BOT : OrigemAlteracao.MANUAL);
    return foto;
  }

  private static void validar(String nome, byte[] bytes) {
    String rotulo = nomeLimpo(nome);
    if (bytes.length == 0) {
      throw new RequisicaoInvalidaException("A foto \"" + rotulo + "\" está vazia.");
    }
    if (bytes.length > TAMANHO_MAXIMO) {
      throw new RequisicaoInvalidaException("A foto \"" + rotulo + "\" tem mais de 10 MB.");
    }
    if (detectarTipo(bytes) == null) {
      throw new RequisicaoInvalidaException(
          "A foto \"" + rotulo + "\" não é aceita: use JPG, PNG ou WebP.");
    }
  }

  /** Descobre o tipo pelo conteúdo do arquivo (não confia no nome nem no cabeçalho enviado). */
  public static String detectarTipo(byte[] b) {
    if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
      return "image/jpeg";
    }
    if (b.length >= 8
        && (b[0] & 0xFF) == 0x89
        && b[1] == 'P'
        && b[2] == 'N'
        && b[3] == 'G'
        && b[4] == 0x0D
        && b[5] == 0x0A
        && b[6] == 0x1A
        && b[7] == 0x0A) {
      return "image/png";
    }
    if (b.length >= 12
        && b[0] == 'R'
        && b[1] == 'I'
        && b[2] == 'F'
        && b[3] == 'F'
        && b[8] == 'W'
        && b[9] == 'E'
        && b[10] == 'B'
        && b[11] == 'P') {
      return "image/webp";
    }
    return null;
  }

  private static String extensao(String tipo) {
    return switch (tipo) {
      case "image/jpeg" -> "jpg";
      case "image/png" -> "png";
      default -> "webp";
    };
  }

  private static String nomeLimpo(String nome) {
    if (nome == null || nome.isBlank()) {
      return "foto";
    }
    String semPasta = nome.replace('\\', '/');
    semPasta = semPasta.substring(semPasta.lastIndexOf('/') + 1);
    return semPasta.length() > 200 ? semPasta.substring(0, 200) : semPasta;
  }

  private Veiculo exigirVeiculo(UUID id) {
    return veiculos
        .findById(id)
        .orElseThrow(() -> new NaoEncontradoException("Veículo não encontrado."));
  }
}
