package br.com.autocompare.comparador;

import br.com.autocompare.comum.NaoEncontradoException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * Comparações de veículos salvas. A cópia dos dados do momento fica em {@code jsonb}, sem chave
 * estrangeira: editar ou excluir veículos não muda nem apaga uma comparação salva.
 */
@Service
@RequiredArgsConstructor
public class ComparacaoVeiculosService {

  public record Resumo(
      UUID id, String nome, TipoComparacao tipo, OffsetDateTime criadoEm, int quantidadeVeiculos) {}

  public record Resposta(
      UUID id,
      String nome,
      TipoComparacao tipo,
      OffsetDateTime criadoEm,
      List<String> veiculoIds,
      Map<String, Object> pesos,
      Map<String, Object> resultado) {}

  private static final TypeReference<Map<String, Object>> MAPA = new TypeReference<>() {};

  private final ComparadorService comparador;
  private final ComparacaoVeiculosRepository repositorio;
  private final ObjectMapper json;

  @Transactional
  public Resposta salvar(ComparadorRequisicoes.Salvar pedido) {
    Object resultado;
    Map<String, Object> pesos = null;
    if (pedido.tipo() == TipoComparacao.DESTAQUES) {
      resultado = comparador.destaques(pedido.veiculoIds());
    } else {
      ResultadoPontuacao r =
          comparador.pontuacao(pedido.veiculoIds(), pedido.modo(), pedido.pesos());
      resultado = r;
      pesos = json.convertValue(r.pesos(), MAPA);
    }
    ComparacaoVeiculos c = new ComparacaoVeiculos();
    c.setNome(pedido.nome().trim());
    c.setTipo(pedido.tipo());
    c.setVeiculoIds(pedido.veiculoIds().stream().map(UUID::toString).toList());
    c.setPesos(pesos);
    c.setDados(json.convertValue(resultado, MAPA));
    return resposta(repositorio.save(c));
  }

  @Transactional(readOnly = true)
  public List<Resumo> listar() {
    return repositorio.findAll(Sort.by(Sort.Direction.DESC, "criadoEm").and(Sort.by("id"))).stream()
        .map(
            c ->
                new Resumo(
                    c.getId(), c.getNome(), c.getTipo(), c.getCriadoEm(), c.getVeiculoIds().size()))
        .toList();
  }

  @Transactional(readOnly = true)
  public Resposta buscar(UUID id) {
    return resposta(obter(id));
  }

  @Transactional
  public void excluir(UUID id) {
    repositorio.delete(obter(id)); // só a comparação; os veículos não são tocados
  }

  private ComparacaoVeiculos obter(UUID id) {
    return repositorio
        .findById(id)
        .orElseThrow(() -> new NaoEncontradoException("Comparação de veículos não encontrada."));
  }

  private static Resposta resposta(ComparacaoVeiculos c) {
    return new Resposta(
        c.getId(),
        c.getNome(),
        c.getTipo(),
        c.getCriadoEm(),
        c.getVeiculoIds(),
        c.getPesos(),
        c.getDados());
  }
}
