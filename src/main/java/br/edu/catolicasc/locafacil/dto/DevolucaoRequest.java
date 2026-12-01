package br.edu.catolicasc.locafacil.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record DevolucaoRequest(@NotNull @Min(0) Integer kmFinal, Long filialDevolucaoId) {
}
