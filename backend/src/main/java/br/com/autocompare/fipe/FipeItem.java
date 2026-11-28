package br.com.autocompare.fipe;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Item de lista da FIPE (marca, modelo ou ano), com o código e o nome. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record FipeItem(String code, String name) {}
