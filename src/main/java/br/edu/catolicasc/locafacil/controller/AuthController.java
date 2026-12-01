package br.edu.catolicasc.locafacil.controller;

import br.edu.catolicasc.locafacil.dto.AuthResponse;
import br.edu.catolicasc.locafacil.dto.LoginRequest;
import br.edu.catolicasc.locafacil.dto.RegistroRequest;
import br.edu.catolicasc.locafacil.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    @PostMapping("/login")
    @Operation(summary = "Autentica e retorna token JWT")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return service.login(request);
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cadastra cliente e usuário com perfil CLIENTE")
    public AuthResponse registrar(@Valid @RequestBody RegistroRequest request) {
        return service.registrar(request);
    }
}
