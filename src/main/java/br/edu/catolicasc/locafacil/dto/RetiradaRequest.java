package br.edu.catolicasc.locafacil.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record RetiradaRequest(@NotNull @Min(0) Integer kmInicial) {
}
