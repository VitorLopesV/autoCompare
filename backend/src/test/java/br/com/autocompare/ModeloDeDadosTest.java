package br.com.autocompare;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.autocompare.comparador.ComparacaoVeiculos;
import br.com.autocompare.comparador.ComparacaoVeiculosRepository;
import br.com.autocompare.comparador.TipoComparacao;
import br.com.autocompare.financeiro.InstituicaoFinanceira;
import br.com.autocompare.financeiro.InstituicaoFinanceiraRepository;
import br.com.autocompare.financeiro.RegistroFinanceiro;
import br.com.autocompare.financeiro.RegistroFinanceiroRepository;
import br.com.autocompare.financeiro.StatusProposta;
import br.com.autocompare.financeiro.TipoRegistro;
import br.com.autocompare.financeiro.comparacao.ComparacaoFinanceira;
import br.com.autocompare.financeiro.comparacao.ComparacaoFinanceiraRepository;
import br.com.autocompare.historico.EventoHistorico;
import br.com.autocompare.historico.EventoHistoricoRepository;
import br.com.autocompare.historico.OrigemAlteracao;
import br.com.autocompare.veiculo.Cambio;
import br.com.autocompare.veiculo.Combustivel;
import br.com.autocompare.veiculo.Foto;
import br.com.autocompare.veiculo.FotoRepository;
import br.com.autocompare.veiculo.Veiculo;
import br.com.autocompare.veiculo.VeiculoRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

/** Confere as migrações e as regras do modelo contra um PostgreSQL de verdade (Testcontainers). */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class ModeloDeDadosTest {

  @Autowired JdbcTemplate jdbc;
  @Autowired VeiculoRepository veiculos;
  @Autowired FotoRepository fotos;
  @Autowired EventoHistoricoRepository historico;
  @Autowired InstituicaoFinanceiraRepository instituicoes;
  @Autowired RegistroFinanceiroRepository registros;
  @Autowired ComparacaoFinanceiraRepository comparacoesFinanceiras;
  @Autowired ComparacaoVeiculosRepository comparacoesVeiculos;

  static Veiculo novoVeiculo() {
    Veiculo v = new Veiculo();
    v.setMarca("Honda");
    v.setModelo("Civic");
    v.setAno(2020);
    v.setCambio(Cambio.AUTOMATICO);
    v.setCombustivel(Combustivel.FLEX);
    v.setQuilometragem(42000);
    v.setCor("Prata");
    v.setValorAnunciado(new BigDecimal("118900.00"));
    v.setVendedor("Loja Teste");
    return v;
  }

  @Test
  void migracoesCriamTodasAsTabelas() {
    List<String> tabelas =
        jdbc.queryForList(
            "select table_name from information_schema.tables where table_schema = 'public'",
            String.class);
    assertThat(tabelas)
        .contains(
            "veiculo",
            "foto",
            "evento_historico",
            "instituicao_financeira",
            "registro_financeiro",
            "comparacao_financeira",
            "comparacao_veiculos",
            "execucao_rotina");
  }

  @Test
  void todasAsTabelasTemCriadoEmEAtualizadoEm() {
    List<String> semDatas =
        jdbc.queryForList(
            """
            select t.table_name from information_schema.tables t
            where t.table_schema = 'public' and t.table_name <> 'flyway_schema_history'
              and (select count(*) from information_schema.columns c
                   where c.table_name = t.table_name and c.column_name in ('criado_em','atualizado_em')) < 2
            """,
            String.class);
    assertThat(semDatas).isEmpty();
  }

  @Test
  void salvaEConsultaVeiculoComDatasPreenchidas() {
    Veiculo salvo = veiculos.saveAndFlush(novoVeiculo());
    Veiculo lido = veiculos.findById(salvo.getId()).orElseThrow();
    assertThat(lido.getValorAnunciado()).isEqualByComparingTo("118900.00");
    assertThat(lido.getCriadoEm()).isNotNull();
    assertThat(lido.getAtualizadoEm()).isNotNull();
    assertThat(lido.getEstado().name()).isEqualTo("DISPONIVEL");
  }

  @Test
  void bancoRecusaValoresForaDoPermitido() {
    Veiculo v = novoVeiculo();
    v.setQuilometragem(-1);
    assertThatThrownBy(() -> veiculos.saveAndFlush(v))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void excluirVeiculoNaoApagaComparacoesSalvas() {
    Veiculo v = veiculos.saveAndFlush(novoVeiculo());

    ComparacaoVeiculos cv = new ComparacaoVeiculos();
    cv.setNome("Civic vs outro");
    cv.setTipo(TipoComparacao.PONTUACAO);
    cv.setVeiculoIds(List.of(v.getId().toString()));
    cv.setDados(Map.of("veiculos", List.of(Map.of("id", v.getId().toString(), "marca", "Honda"))));
    cv = comparacoesVeiculos.saveAndFlush(cv);

    ComparacaoFinanceira cf = new ComparacaoFinanceira();
    cf.setNome("Propostas do Civic");
    cf.setQuantidadeRegistros(2);
    cf.setDados(Map.of("registros", List.of()));
    cf = comparacoesFinanceiras.saveAndFlush(cf);

    veiculos.deleteById(v.getId());
    veiculos.flush();

    ComparacaoVeiculos lida = comparacoesVeiculos.findById(cv.getId()).orElseThrow();
    assertThat(lida.getDados()).containsKey("veiculos");
    assertThat(lida.getVeiculoIds()).containsExactly(v.getId().toString());
    assertThat(comparacoesFinanceiras.findById(cf.getId())).isPresent();
  }

  @Test
  void excluirVeiculoMantemHistoricoApagaFotosEDesvinculaRegistros() {
    Veiculo v = veiculos.saveAndFlush(novoVeiculo());

    EventoHistorico e = new EventoHistorico();
    e.setVeiculoId(v.getId());
    e.setVeiculoDescricao(v.descricao());
    e.setCampo("Estado");
    e.setValorAnterior("DISPONIVEL");
    e.setNovoValor("EM_NEGOCIACAO");
    e.setOrigem(OrigemAlteracao.MANUAL);
    e = historico.saveAndFlush(e);

    Foto f = new Foto();
    f.setVeiculoId(v.getId());
    f.setNomeOriginal("frente.jpg");
    f.setArquivo("abc.jpg");
    f.setTipoConteudo("image/jpeg");
    f.setTamanhoBytes(1000L);
    f = fotos.saveAndFlush(f);

    InstituicaoFinanceira banco = new InstituicaoFinanceira();
    banco.setNome("Banco Teste");
    banco = instituicoes.saveAndFlush(banco);
    RegistroFinanceiro r = new RegistroFinanceiro();
    r.setTipo(TipoRegistro.PROPOSTA);
    r.setInstituicaoId(banco.getId());
    r.setVeiculoId(v.getId());
    r.setValorVeiculo(new BigDecimal("100000.00"));
    r.setValorEntrada(new BigDecimal("20000.00"));
    r.setValorFinanciado(new BigDecimal("80000.00"));
    r.setQuantidadeParcelas(48);
    r.setValorParcela(new BigDecimal("2300.00"));
    r.setStatus(StatusProposta.EM_ANALISE);
    r = registros.saveAndFlush(r);

    veiculos.deleteById(v.getId());
    veiculos.flush();

    EventoHistorico eventoDepois = historico.findById(e.getId()).orElseThrow();
    assertThat(eventoDepois.getVeiculoId()).isNull();
    assertThat(eventoDepois.getVeiculoDescricao()).isEqualTo("Honda Civic 2020");
    assertThat(fotos.findById(f.getId())).isEmpty();
    assertThat(registros.findById(r.getId()).orElseThrow().getVeiculoId()).isNull();
  }

  @Test
  void simulacaoNaoAceitaStatusNemValoresDeProposta() {
    RegistroFinanceiro r = new RegistroFinanceiro();
    r.setTipo(TipoRegistro.SIMULACAO);
    r.setValorVeiculo(new BigDecimal("100000.00"));
    r.setValorEntrada(new BigDecimal("20000.00"));
    r.setTaxaJurosMensal(new BigDecimal("1.490000"));
    r.setQuantidadeParcelas(48);
    r.setStatus(StatusProposta.APROVADA);
    assertThatThrownBy(() -> registros.saveAndFlush(r))
        .isInstanceOf(DataIntegrityViolationException.class);
  }
}
