package br.edu.catolicasc.locafacil.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record RegistroRequest(
        @NotBlank @Size(max = 120) String nome,
        @NotBlank @Pattern(regexp = "\\d{11}", message = "CPF deve conter 11 dígitos") String cpf,
        @Size(max = 20) String telefone,
        @Size(max = 200) String endereco,
        @NotBlank @Email @Size(max = 120) String email,
        @NotBlank @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres") String senha,
        @NotBlank @Size(max = 20) String numeroCnh,
        @NotBlank @Pattern(regexp = "[A-E]{1,3}", message = "Categoria da CNH inválida") String categoriaCnh,
        @NotNull LocalDate validadeCnh) {
}
