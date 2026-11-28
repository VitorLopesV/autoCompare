package br.com.autocompare.health;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Testa o endpoint de saúde sem banco (rápido, sem Docker). */
@WebMvcTest(HealthController.class)
class HealthControllerTest {

  @Autowired MockMvc mvc;
  @MockitoBean JdbcTemplate jdbc;

  @Test
  void bancoRespondendo() throws Exception {
    when(jdbc.queryForObject(anyString(), eq(Integer.class))).thenReturn(1);
    mvc.perform(get("/api/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.banco").value("ok"));
  }

  @Test
  void bancoForaDoAr() throws Exception {
    when(jdbc.queryForObject(anyString(), eq(Integer.class)))
        .thenThrow(new DataAccessResourceFailureException("sem conexão"));
    mvc.perform(get("/api/health"))
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.status").value("erro"))
        .andExpect(jsonPath("$.banco").value("indisponivel"));
  }
}
