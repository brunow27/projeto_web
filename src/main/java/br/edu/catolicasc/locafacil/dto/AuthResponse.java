package br.edu.catolicasc.locafacil.dto;

public record AuthResponse(String accessToken, String tokenType, long expiresIn, UsuarioResponse usuario) {
}
