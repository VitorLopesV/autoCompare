package br.com.autocompare;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/** Sobe a aplicação inteira contra um PostgreSQL de verdade (Testcontainers, precisa de Docker). */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "autocompare.cors.origins=https://autocompare.vercel.app")
@AutoConfigureMockMvc
class AutocompareBackendApplicationTests {

  @Autowired MockMvc mvc;
  @Autowired JdbcTemplate jdbc;

  @Test
  void flywayRodaAsMigracoesNaInicializacao() {
    Integer aplicadas =
        jdbc.queryForObject(
            "select count(*) from flyway_schema_history where success", Integer.class);
    assertThat(aplicadas).isPositive();
  }

  @Test
  void healthRespondeComBancoOk() throws Exception {
    mvc.perform(get("/api/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("ok"))
        .andExpect(jsonPath("$.banco").value("ok"));
  }

  @Test
  void frontPublicadoPodeChamarOBackLocal() throws Exception {
    mvc.perform(
            options("/api/health")
                .header("Origin", "https://autocompare.vercel.app")
                .header("Access-Control-Request-Method", "GET")
                .header("Access-Control-Request-Private-Network", "true"))
        .andExpect(status().isOk())
        .andExpect(header().string("Access-Control-Allow-Origin", "https://autocompare.vercel.app"))
        .andExpect(header().string("Access-Control-Allow-Private-Network", "true"));
  }

  @Test
  void outroSiteNaoPodeChamarABackLocal() throws Exception {
    mvc.perform(
            options("/api/health")
                .header("Origin", "https://site-qualquer.com")
                .header("Access-Control-Request-Method", "GET"))
        .andExpect(status().isForbidden());
  }
}
