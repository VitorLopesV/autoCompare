package br.com.autocompare.financeiro;

import br.com.autocompare.comum.ConflitoException;
import br.com.autocompare.comum.NaoEncontradoException;
import br.com.autocompare.comum.Pagina;
import br.com.autocompare.comum.RequisicaoInvalidaException;
import br.com.autocompare.veiculo.Veiculo;
import br.com.autocompare.veiculo.VeiculoRepository;
import jakarta.persistence.criteria.Predicate;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RegistroFinanceiroService {

  private final RegistroFinanceiroRepository registros;
  private final InstituicaoFinanceiraRepository instituicoes;
  private final VeiculoRepository veiculos;
  private final Validator validador;

  @Transactional(readOnly = true)
  public Pagina<RegistroResposta> listar(
      TipoRegistro tipo,
      UUID instituicaoId,
      StatusProposta status,
      UUID veiculoId,
      Pageable pageable) {
    Specification<RegistroFinanceiro> filtro =
        (root, query, cb) -> {
          List<Predicate> p = new ArrayList<>();
          if (tipo != null) {
            p.add(cb.equal(root.get("tipo"), tipo));
          }
          if (instituicaoId != null) {
            p.add(cb.equal(root.get("instituicaoId"), instituicaoId));
          }
          if (status != null) {
            p.add(cb.equal(root.get("status"), status));
          }
          if (veiculoId != null) {
            p.add(cb.equal(root.get("veiculoId"), veiculoId));
          }
          return cb.and(p.toArray(new Predicate[0]));
        };
    Page<RegistroFinanceiro> pagina = registros.findAll(filtro, pageable);
    Resolvedor resolvedor = new Resolvedor(pagina.getContent());
    return Pagina.de(pagina, resolvedor::resposta);
  }

  @Transactional(readOnly = true)
  public RegistroResposta buscar(UUID id) {
    return resposta(obter(id));
  }

  @Transactional
  public RegistroResposta criar(RegistroEntrada e) {
    validar(e);
    RegistroFinanceiro r = new RegistroFinanceiro();
    r.setTipo(e.tipo());
    aplicar(r, e);
    if (r.getTipo() == TipoRegistro.PROPOSTA && r.getStatus() == null) {
      r.setStatus(StatusProposta.EM_ANALISE);
    }
    return resposta(registros.save(r));
  }

  @Transactional
  public RegistroResposta editar(UUID id, RegistroEntrada e) {
    RegistroFinanceiro r = obter(id);
    if (e.tipo() != r.getTipo()) {
      throw new ConflitoException(
          "Não é possível trocar o tipo do registro. Crie um novo registro do outro tipo.");
    }
    validar(e);
    StatusProposta statusAtual = r.getStatus();
    aplicar(r, e);
    if (r.getTipo() == TipoRegistro.PROPOSTA && r.getStatus() == null) {
      r.setStatus(statusAtual == null ? StatusProposta.EM_ANALISE : statusAtual);
    }
    return resposta(registros.save(r));
  }

  @Transactional
  public void excluir(UUID id) {
    registros.delete(obter(id));
  }

  /** Cópia independente do registro. Proposta duplicada volta a "Em análise". */
  @Transactional
  public RegistroResposta duplicar(UUID id) {
    RegistroFinanceiro o = obter(id);
    RegistroFinanceiro c = new RegistroFinanceiro();
    c.setTipo(o.getTipo());
    c.setInstituicaoId(o.getInstituicaoId());
    c.setVeiculoId(o.getVeiculoId());
    c.setValorVeiculo(o.getValorVeiculo());
    c.setValorEntrada(o.getValorEntrada());
    c.setValorFinanciado(o.getValorFinanciado());
    c.setTaxaJurosMensal(o.getTaxaJurosMensal());
    c.setQuantidadeParcelas(o.getQuantidadeParcelas());
    c.setValorParcela(o.getValorParcela());
    c.setObservacoes(o.getObservacoes());
    c.setStatus(o.getTipo() == TipoRegistro.PROPOSTA ? StatusProposta.EM_ANALISE : null);
    return resposta(registros.save(c));
  }

  /** Só propostas têm status. */
  @Transactional
  public RegistroResposta trocarStatus(UUID id, StatusProposta status) {
    RegistroFinanceiro r = obter(id);
    if (r.getTipo() != TipoRegistro.PROPOSTA) {
      throw new ConflitoException("Simulações próprias não têm status.");
    }
    r.setStatus(status);
    return resposta(registros.save(r));
  }

  /** Associa, troca ou remove ({@code null}) o veículo, sem tocar nos valores financeiros. */
  @Transactional
  public RegistroResposta vincularVeiculo(UUID id, UUID veiculoId) {
    RegistroFinanceiro r = obter(id);
    if (veiculoId != null && !veiculos.existsById(veiculoId)) {
      throw new NaoEncontradoException("Veículo não encontrado.");
    }
    r.setVeiculoId(veiculoId);
    return resposta(registros.save(r));
  }

  /** Vários registros, na ordem pedida; falha se algum não existir. */
  @Transactional(readOnly = true)
  public List<RegistroResposta> buscarVarios(List<UUID> ids) {
    Map<UUID, RegistroFinanceiro> achados =
        registros.findAllById(ids).stream()
            .collect(Collectors.toMap(RegistroFinanceiro::getId, Function.identity()));
    List<RegistroFinanceiro> lista = new ArrayList<>();
    for (UUID id : ids) {
      RegistroFinanceiro r = achados.get(id);
      if (r == null) {
        throw new NaoEncontradoException("Registro financeiro não encontrado: " + id);
      }
      lista.add(r);
    }
    Resolvedor resolvedor = new Resolvedor(lista);
    return lista.stream().map(resolvedor::resposta).toList();
  }

  public RegistroFinanceiro obter(UUID id) {
    return registros
        .findById(id)
        .orElseThrow(() -> new NaoEncontradoException("Registro financeiro não encontrado."));
  }

  /** Regras que dependem do tipo de registro. */
  private void validar(RegistroEntrada e) {
    // Regras dos campos (Bean Validation) e regras do tipo juntas, para o usuário ver tudo de uma
    // vez.
    Map<String, String> campos = new LinkedHashMap<>();
    for (ConstraintViolation<RegistroEntrada> v : validador.validate(e)) {
      campos.putIfAbsent(v.getPropertyPath().toString(), v.getMessage());
    }
    if (e.tipo() == TipoRegistro.SIMULACAO) {
      if (e.taxaJurosMensal() == null) {
        campos.put("taxaJurosMensal", "Informe a taxa de juros mensal.");
      }
      if (e.valorFinanciado() != null) {
        campos.put("valorFinanciado", "Na simulação o sistema calcula o valor financiado.");
      }
      if (e.valorParcela() != null) {
        campos.put("valorParcela", "Na simulação o sistema calcula o valor da parcela.");
      }
      if (e.status() != null) {
        campos.put("status", "Simulações próprias não têm status.");
      }
      if (e.valorVeiculo() != null
          && e.valorEntrada() != null
          && e.valorEntrada().compareTo(e.valorVeiculo()) >= 0) {
        campos.put("valorEntrada", "A entrada deve ser menor que o valor do veículo.");
      }
    } else if (e.tipo() == TipoRegistro.PROPOSTA) {
      if (e.instituicaoId() == null) {
        campos.put("instituicaoId", "Informe a instituição financeira.");
      }
      if (e.valorFinanciado() == null) {
        campos.put("valorFinanciado", "Informe o valor financiado.");
      }
      if (e.valorParcela() == null) {
        campos.put("valorParcela", "Informe o valor da parcela.");
      }
    }
    if (e.instituicaoId() != null && !instituicoes.existsById(e.instituicaoId())) {
      campos.put("instituicaoId", "Instituição financeira não encontrada.");
    }
    if (e.veiculoId() != null && !veiculos.existsById(e.veiculoId())) {
      campos.put("veiculoId", "Veículo não encontrado.");
    }
    if (!campos.isEmpty()) {
      throw new RequisicaoInvalidaException("Há campos inválidos.", campos);
    }
  }

  /** Copia os valores exatamente como informados (só ajusta a escala dos centavos). */
  private static void aplicar(RegistroFinanceiro r, RegistroEntrada e) {
    r.setInstituicaoId(e.instituicaoId());
    r.setVeiculoId(e.veiculoId());
    r.setValorVeiculo(dinheiro(e.valorVeiculo()));
    r.setValorEntrada(dinheiro(e.valorEntrada()));
    r.setValorFinanciado(dinheiro(e.valorFinanciado()));
    r.setTaxaJurosMensal(
        e.taxaJurosMensal() == null
            ? null
            : e.taxaJurosMensal().setScale(6, RoundingMode.UNNECESSARY));
    r.setQuantidadeParcelas(e.quantidadeParcelas());
    r.setValorParcela(dinheiro(e.valorParcela()));
    r.setStatus(e.tipo() == TipoRegistro.PROPOSTA ? e.status() : null);
    r.setObservacoes(InstituicaoService.vazioParaNulo(e.observacoes()));
  }

  private static BigDecimal dinheiro(BigDecimal v) {
    return v == null ? null : v.setScale(2, RoundingMode.UNNECESSARY);
  }

  RegistroResposta resposta(RegistroFinanceiro r) {
    return new Resolvedor(List.of(r)).resposta(r);
  }

  /** Busca de uma vez as instituições e os veículos citados, para evitar uma consulta por linha. */
  private final class Resolvedor {
    private final Map<UUID, InstituicaoFinanceira> instituicoesPorId;
    private final Map<UUID, Veiculo> veiculosPorId;

    Resolvedor(List<RegistroFinanceiro> lista) {
      Set<UUID> instituicaoIds = new HashSet<>();
      Set<UUID> veiculoIds = new HashSet<>();
      for (RegistroFinanceiro r : lista) {
        if (r.getInstituicaoId() != null) instituicaoIds.add(r.getInstituicaoId());
        if (r.getVeiculoId() != null) veiculoIds.add(r.getVeiculoId());
      }
      instituicoesPorId =
          instituicoes.findAllById(instituicaoIds).stream()
              .collect(Collectors.toMap(InstituicaoFinanceira::getId, Function.identity()));
      veiculosPorId =
          veiculos.findAllById(veiculoIds).stream()
              .collect(Collectors.toMap(Veiculo::getId, Function.identity()));
    }

    RegistroResposta resposta(RegistroFinanceiro r) {
      InstituicaoFinanceira i = instituicoesPorId.get(r.getInstituicaoId());
      Veiculo v = veiculosPorId.get(r.getVeiculoId());
      return RegistroResposta.de(
          r,
          i == null ? null : new RegistroResposta.Resumo(i.getId(), i.getNome()),
          v == null ? null : new RegistroResposta.Resumo(v.getId(), v.descricao()));
    }
  }
}
