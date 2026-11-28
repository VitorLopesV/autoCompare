package br.com.autocompare.financeiro;

import br.com.autocompare.comum.NaoEncontradoException;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class InstituicaoService {

  private final InstituicaoFinanceiraRepository repositorio;

  @Transactional(readOnly = true)
  public List<InstituicaoResposta> listar() {
    return repositorio.findAll(Sort.by("nome").ascending().and(Sort.by("id"))).stream()
        .map(InstituicaoResposta::de)
        .toList();
  }

  @Transactional(readOnly = true)
  public InstituicaoResposta buscar(UUID id) {
    return InstituicaoResposta.de(obter(id));
  }

  @Transactional
  public InstituicaoResposta criar(InstituicaoEntrada e) {
    InstituicaoFinanceira i = new InstituicaoFinanceira();
    aplicar(i, e);
    return InstituicaoResposta.de(repositorio.save(i));
  }

  @Transactional
  public InstituicaoResposta editar(UUID id, InstituicaoEntrada e) {
    InstituicaoFinanceira i = obter(id);
    aplicar(i, e);
    return InstituicaoResposta.de(repositorio.save(i));
  }

  InstituicaoFinanceira obter(UUID id) {
    return repositorio
        .findById(id)
        .orElseThrow(() -> new NaoEncontradoException("Instituição financeira não encontrada."));
  }

  private static void aplicar(InstituicaoFinanceira i, InstituicaoEntrada e) {
    i.setNome(e.nome().trim());
    i.setTipo(vazioParaNulo(e.tipo()));
    i.setObservacoes(vazioParaNulo(e.observacoes()));
  }

  static String vazioParaNulo(String s) {
    return s == null || s.isBlank() ? null : s.trim();
  }
}
