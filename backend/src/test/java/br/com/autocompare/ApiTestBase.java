package br.com.autocompare;

import br.com.autocompare.fipe.FipeClient;
import br.com.autocompare.importacao.BaixadorDeImagens;
import br.com.autocompare.importacao.BaixadorDePagina;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

/** Base dos testes de API: aplicação inteira contra PostgreSQL (Testcontainers), banco limpo. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(
    properties = {"autocompare.fotos.dir=target/test-fotos", "autocompare.rotinas.ativas=false"})
@AutoConfigureMockMvc
public abstract class ApiTestBase {

  /** Nenhum teste de API acessa a internet: a FIPE é simulada (por padrão, sem correspondência). */
  @MockitoBean protected FipeClient fipeClient;

  /** Importação e monitoramento também não acessam a internet nos testes. */
  @MockitoBean protected BaixadorDePagina baixadorDePagina;

  @MockitoBean protected BaixadorDeImagens baixadorDeImagens;

  @Autowired protected MockMvc mvc;
  @Autowired protected ObjectMapper json;
  @Autowired protected JdbcTemplate jdbc;

  @BeforeEach
  void limparBanco() {
    jdbc.execute(
        "TRUNCATE evento_historico, foto, registro_financeiro, instituicao_financeira,"
            + " comparacao_financeira, comparacao_veiculos, execucao_rotina, veiculo CASCADE");
  }

  /** Corpo válido de cadastro de veículo (os 9 campos obrigatórios). */
  protected static Map<String, Object> veiculo(String marca, String modelo, int ano, double preco) {
    Map<String, Object> m = new LinkedHashMap<>();
    m.put("marca", marca);
    m.put("modelo", modelo);
    m.put("ano", ano);
    m.put("cambio", "AUTOMATICO");
    m.put("combustivel", "FLEX");
    m.put("quilometragem", 40000);
    m.put("cor", "Prata");
    m.put("valorAnunciado", preco);
    m.put("vendedor", "Loja Teste");
    return m;
  }

  protected String corpo(Object objeto) {
    return json.writeValueAsString(objeto);
  }
}
