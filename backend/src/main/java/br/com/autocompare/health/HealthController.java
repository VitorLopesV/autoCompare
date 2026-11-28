package br.com.autocompare.health;

import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Diz ao front-end se o back-end está no ar e se o banco responde.
 *
 * <p>{@code GET /api/health} devolve 200 com {@code {"status":"ok","banco":"ok"}}, ou 503 com
 * {@code {"status":"erro","banco":"indisponivel"}} quando o PostgreSQL não responde.
 */
@RestController
@RequestMapping("/api")
public class HealthController {

  private final JdbcTemplate jdbc;

  public HealthController(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @GetMapping("/health")
  public ResponseEntity<Map<String, String>> health() {
    try {
      jdbc.queryForObject("select 1", Integer.class);
      return ResponseEntity.ok(Map.of("status", "ok", "banco", "ok"));
    } catch (DataAccessException e) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
          .body(Map.of("status", "erro", "banco", "indisponivel"));
    }
  }
}
