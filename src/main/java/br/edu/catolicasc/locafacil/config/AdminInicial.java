package br.edu.catolicasc.locafacil.config;

import br.edu.catolicasc.locafacil.entity.Perfil;
import br.edu.catolicasc.locafacil.entity.Usuario;
import br.edu.catolicasc.locafacil.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "locafacil.admin.bootstrap.enabled", havingValue = "true", matchIfMissing = true)
public class AdminInicial implements CommandLineRunner {
    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;

    @Value("${locafacil.admin.email:admin@locafacil.local}")
    private String email;

    @Value("${locafacil.admin.password:Admin@123456}")
    private String senha;

    public AdminInicial(UsuarioRepository usuarios, PasswordEncoder passwordEncoder) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        Usuario existente = usuarios.findByEmailIgnoreCase(email).orElse(null);
        if (existente != null) {
            if (existente.getNome() == null || existente.getNome().isBlank()) {
                existente.setNome("Administrador");
                usuarios.save(existente);
            }
            return;
        }
        if (senha == null || senha.length() < 8) {
            throw new IllegalStateException("A senha inicial do administrador precisa ter pelo menos 8 caracteres");
        }
        Usuario admin = new Usuario();
        admin.setNome("Administrador");
        admin.setEmail(email.trim().toLowerCase());
        admin.setSenhaHash(passwordEncoder.encode(senha));
        admin.setPerfil(Perfil.ADMIN);
        admin.setAtivo(true);
        usuarios.save(admin);
    }
}
