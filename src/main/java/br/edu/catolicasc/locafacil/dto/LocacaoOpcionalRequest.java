package br.edu.catolicasc.locafacil.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record LocacaoOpcionalRequest(@NotNull Long opcionalId, @Min(1) int quantidade) {
}
