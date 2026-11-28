package br.com.autocompare.veiculo;

import br.com.autocompare.comum.NaoEncontradoException;
import br.com.autocompare.comum.Pagina;
import br.com.autocompare.comum.RequisicaoInvalidaException;
import br.com.autocompare.fipe.FipeService;
import br.com.autocompare.historico.HistoricoService;
import br.com.autocompare.historico.OrigemAlteracao;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class VeiculoService {

  private final VeiculoRepository veiculos;
  private final FotoRepository fotos;
  private final FotoArmazenamento armazenamento;
  private final HistoricoService historico;
  private final FipeService fipe;
  private final FotoService fotoService;

  @Transactional(readOnly = true)
  public Pagina<VeiculoResposta> listar(VeiculoFiltro filtro, Pageable pageable) {
    Page<Veiculo> pagina = veiculos.findAll(filtro.comoSpecification(), pageable);
    List<UUID> ids = pagina.getContent().stream().map(Veiculo::getId).toList();
    Map<UUID, List<Foto>> fotosPorVeiculo =
        ids.isEmpty()
            ? Map.of()
            : fotos.findByVeiculoIdInOrderByOrdemAscCriadoEmAsc(ids).stream()
                .collect(Collectors.groupingBy(Foto::getVeiculoId));
    return Pagina.de(pagina, v -> resposta(v, fotosPorVeiculo.getOrDefault(v.getId(), List.of())));
  }

  @Transactional(readOnly = true)
  public VeiculoResposta buscar(UUID id) {
    return resposta(obter(id));
  }

  @Transactional
  public VeiculoResposta criar(VeiculoEntrada entrada) {
    Veiculo v = new Veiculo();
    VeiculoCampos.aplicar(v, entrada);
    v.setCamposAutomaticos(camposAutomaticosValidos(entrada.camposAutomaticos()));
    v = veiculos.save(v);
    historico.registrar(v, "Cadastro", null, "Veículo cadastrado", OrigemAlteracao.MANUAL);
    fipe.atualizar(v);
    fotoService.adotarImportadas(v, entrada.fotosImportadas());
    return resposta(v);
  }

  /** Edita o veículo; cada campo que mudou gera um evento {@code MANUAL} no histórico. */
  @Transactional
  public VeiculoResposta editar(UUID id, VeiculoEntrada entrada) {
    Veiculo v = obter(id);
    Map<String, Object> antes = VeiculoCampos.valores(v);
    VeiculoCampos.aplicar(v, entrada);
    Map<String, Object> depois = VeiculoCampos.valores(v);

    List<String> automaticos = new ArrayList<>(v.getCamposAutomaticos());
    for (Map.Entry<String, Object> campo : depois.entrySet()) {
      Object anterior = antes.get(campo.getKey());
      if (!VeiculoCampos.iguais(anterior, campo.getValue())) {
        // O usuário passou a ser a origem do dado.
        automaticos.remove(campo.getKey());
        historico.registrar(
            v,
            VeiculoCampos.ROTULOS.get(campo.getKey()),
            VeiculoCampos.comoTexto(anterior),
            VeiculoCampos.comoTexto(campo.getValue()),
            OrigemAlteracao.MANUAL);
      }
    }
    v.setCamposAutomaticos(automaticos);
    if (mudouIdentificacao(antes, depois)) {
      fipe.atualizar(v);
    }
    return resposta(veiculos.save(v));
  }

  @Transactional
  public VeiculoResposta trocarEstado(UUID id, EstadoVeiculo novo) {
    Veiculo v = obter(id);
    EstadoVeiculo anterior = v.getEstado();
    if (anterior != novo) {
      v.setEstado(novo);
      v = veiculos.save(v);
      historico.registrar(v, "Estado", anterior.name(), novo.name(), OrigemAlteracao.MANUAL);
    }
    return resposta(v);
  }

  /** Exclui o veículo e as fotos. Comparações salvas e o histórico continuam existindo. */
  @Transactional
  public void excluir(UUID id) {
    Veiculo v = obter(id);
    List<Foto> arquivos = fotos.findByVeiculoIdOrderByOrdemAscCriadoEmAsc(id);
    veiculos.delete(v);
    veiculos.flush();
    arquivos.forEach(f -> armazenamento.apagar(f.getArquivo()));
  }

  /** Marca, modelo, versão, ano ou combustível mudaram: a FIPE precisa ser consultada de novo. */
  private static boolean mudouIdentificacao(Map<String, Object> antes, Map<String, Object> depois) {
    return List.of("marca", "modelo", "versao", "ano", "combustivel").stream()
        .anyMatch(c -> !VeiculoCampos.iguais(antes.get(c), depois.get(c)));
  }

  public Veiculo obter(UUID id) {
    return veiculos
        .findById(id)
        .orElseThrow(() -> new NaoEncontradoException("Veículo não encontrado."));
  }

  private VeiculoResposta resposta(Veiculo v) {
    return resposta(v, fotos.findByVeiculoIdOrderByOrdemAscCriadoEmAsc(v.getId()));
  }

  private VeiculoResposta resposta(Veiculo v, List<Foto> fotosDoVeiculo) {
    return VeiculoResposta.de(v, fotosDoVeiculo);
  }

  private static List<String> camposAutomaticosValidos(List<String> campos) {
    if (campos == null) {
      return new ArrayList<>();
    }
    Map<String, String> invalidos = new HashMap<>();
    for (String campo : campos) {
      if (!VeiculoCampos.ROTULOS.containsKey(campo)) {
        invalidos.put("camposAutomaticos", "Campo desconhecido: " + campo);
      }
    }
    if (!invalidos.isEmpty()) {
      throw new RequisicaoInvalidaException("Há campos inválidos.", invalidos);
    }
    return new ArrayList<>(campos.stream().distinct().toList());
  }
}
