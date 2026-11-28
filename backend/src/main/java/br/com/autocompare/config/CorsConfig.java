package br.com.autocompare.config;

import java.util.Arrays;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Libera a API para o front-end.
 *
 * <p>O front publicado na Vercel (https) chama este back-end, que roda em http://localhost:8080 no
 * computador do usuário. Por isso, além do CORS, a resposta autoriza o acesso à rede local ({@code
 * Access-Control-Allow-Private-Network}), exigido pelos navegadores baseados no Chromium quando um
 * site público chama o localhost.
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

  private final String[] origins;

  public CorsConfig(@Value("${autocompare.cors.origins}") String origins) {
    this.origins =
        Arrays.stream(origins.split(","))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .toArray(String[]::new);
  }

  @Override
  public void addCorsMappings(CorsRegistry registry) {
    registry
        .addMapping("/api/**")
        .allowedOrigins(origins)
        .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
        .allowedHeaders("*")
        .allowPrivateNetwork(true)
        .maxAge(3600);
  }
}
