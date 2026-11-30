package br.edu.catolicasc.locafacil.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Dados do cliente com a habilitação (relação 1:1) — RF03. */
public record ClienteRequest(
        @Schema(example = "Maria da Silva")
        @NotBlank(message = "O nome é obrigatório") @Size(max = 120) String nome,
        @Schema(example = "12345678901", description = "Somente números; pontos e traço são removidos")
        @NotBlank(message = "O CPF é obrigatório")
        @Pattern(regexp = "^\\d{3}\\.?\\d{3}\\.?\\d{3}-?\\d{2}$", message = "CPF deve ter 11 dígitos") String cpf,
        @Schema(example = "(47) 99999-0000") @Size(max = 20) String telefone,
        @Schema(example = "Rua das Flores, 100 - Jaraguá do Sul") @Size(max = 200) String endereco,
        @Schema(example = "01234567890")
        @NotBlank(message = "O número da CNH é obrigatório") @Size(max = 20) String numeroCnh,
        @Schema(example = "B")
        @NotBlank(message = "A categoria da CNH é obrigatória")
        @Pattern(regexp = "^[A-Ea-e]{1,3}$", message = "Categoria da CNH inválida") String categoriaCnh,
        @Schema(example = "2030-05-20")
        @NotNull(message = "A validade da CNH é obrigatória") LocalDate validadeCnh) {
}
