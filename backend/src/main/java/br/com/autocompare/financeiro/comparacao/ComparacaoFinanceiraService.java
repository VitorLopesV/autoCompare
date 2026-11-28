package br.com.autocompare.financeiro.comparacao;

import br.com.autocompare.comum.NaoEncontradoException;
import br.com.autocompare.comum.RequisicaoInvalidaException;
import br.com.autocompare.financeiro.RegistroFinanceiroService;
import br.com.autocompare.financeiro.RegistroResposta;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
public class ComparacaoFinanceiraService {

  private final RegistroFinanceiroService registros;
  private final ComparacaoFinanceiraRepository repositorio;
  private final ObjectMapper json;

  /** Compara sem salvar. */
  @Transactional(readOnly = true)
  public ResultadoComparacao calcular(List<UUID> registroIds) {
    exigirSemRepeticao(registroIds);
    List<RegistroResposta> lista = registros.buscarVarios(registroIds);
    return ComparadorFinanceiro.comparar(lista);
  }

  /**
   * Salva com uma cópia dos valores de agora: editar os registros depois não muda esta comparação.
   */
  @Transactional
  public ComparacaoFinanceiraResposta salvar(String nome, List<UUID> registroIds) {
    ResultadoComparacao resultado = calcular(registroIds);
    ComparacaoFinanceira c = new ComparacaoFinanceira();
    c.setNome(nome.trim());
    c.setQuantidadeRegistros(registroIds.size());
    c.setDados(
        json.convertValue(
            resultado, new tools.jackson.core.type.TypeReference<Map<String, Object>>() {}));
    return resposta(repositorio.save(c));
  }

  @Transactional(readOnly = true)
  public List<ComparacaoFinanceiraResumo> listar() {
    return repositorio.findAll(Sort.by(Sort.Direction.DESC, "criadoEm").and(Sort.by("id"))).stream()
        .map(
            c ->
                new ComparacaoFinanceiraResumo(
                    c.getId(), c.getNome(), c.getCriadoEm(), c.getQuantidadeRegistros()))
        .toList();
  }

  @Transactional(readOnly = true)
  public ComparacaoFinanceiraResposta buscar(UUID id) {
    return resposta(
        repositorio
            .findById(id)
            .orElseThrow(
                () -> new NaoEncontradoException("Comparação financeira não encontrada.")));
  }

  private ComparacaoFinanceiraResposta resposta(ComparacaoFinanceira c) {
    ResultadoComparacao r = json.convertValue(c.getDados(), ResultadoComparacao.class);
    return new ComparacaoFinanceiraResposta(
        c.getId(),
        c.getNome(),
        c.getCriadoEm(),
        c.getQuantidadeRegistros(),
        r.itens(),
        r.destaques());
  }

  private static void exigirSemRepeticao(List<UUID> ids) {
    Set<UUID> vistos = new HashSet<>();
    for (UUID id : ids) {
      if (!vistos.add(id)) {
        throw new RequisicaoInvalidaException(
            "Há campos inválidos.",
            Map.of("registroIds", "O mesmo registro não pode ser comparado duas vezes."));
      }
    }
  }
}
