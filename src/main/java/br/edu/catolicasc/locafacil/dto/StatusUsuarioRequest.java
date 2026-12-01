package br.edu.catolicasc.locafacil.dto;

import jakarta.validation.constraints.NotNull;

public record StatusUsuarioRequest(@NotNull Boolean ativo) {
}
