package br.com.autocompare;

import org.springframework.boot.SpringApplication;

public class TestAutocompareBackendApplication {

  public static void main(String[] args) {
    SpringApplication.from(AutocompareBackendApplication::main)
        .with(TestcontainersConfiguration.class)
        .run(args);
  }
}
