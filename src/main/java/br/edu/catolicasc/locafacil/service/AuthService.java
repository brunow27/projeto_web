package br.edu.catolicasc.locafacil.service;

import br.edu.catolicasc.locafacil.dto.AuthResponse;
import br.edu.catolicasc.locafacil.dto.LoginRequest;
import br.edu.catolicasc.locafacil.dto.RegistroRequest;
import br.edu.catolicasc.locafacil.dto.UsuarioResponse;
import br.edu.catolicasc.locafacil.entity.Cliente;
import br.edu.catolicasc.locafacil.entity.Habilitacao;
import br.edu.catolicasc.locafacil.entity.Perfil;
import br.edu.catolicasc.locafacil.entity.Usuario;
import br.edu.catolicasc.locafacil.exception.ConflitoException;
import br.edu.catolicasc.locafacil.repository.ClienteRepository;
import br.edu.catolicasc.locafacil.repository.HabilitacaoRepository;
import br.edu.catolicasc.locafacil.repository.UsuarioRepository;
import br.edu.catolicasc.locafacil.security.JwtService;
import java.time.LocalDate;
import java.util.Locale;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final AuthenticationManager authenticationManager;
    private final UsuarioRepository usuarios;
    private final ClienteRepository clientes;
    private final HabilitacaoRepository habilitacoes;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(AuthenticationManager authenticationManager, UsuarioRepository usuarios,
            ClienteRepository clientes, HabilitacaoRepository habilitacoes,
            PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.usuarios = usuarios;
        this.clientes = clientes;
        this.habilitacoes = habilitacoes;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = normalizarEmail(request.email());
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.senha()));
        Usuario usuario = usuarios.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new IllegalArgumentException("Credenciais inválidas"));
        return resposta(usuario);
    }

    @Transactional
    public AuthResponse registrar(RegistroRequest request) {
        String email = normalizarEmail(request.email());
        String cpf = request.cpf().replaceAll("\\D", "");
        String numeroCnh = request.numeroCnh().trim();

        if (usuarios.existsByEmailIgnoreCase(email)) {
            throw new ConflitoException("Já existe um usuário com este e-mail");
        }
        if (clientes.existsByCpf(cpf)) {
            throw new ConflitoException("Já existe um cliente com este CPF");
        }
        if (habilitacoes.existsByNumeroCnh(numeroCnh)) {
            throw new ConflitoException("Já existe uma habilitação com este número");
        }
        if (request.validadeCnh() == null || request.validadeCnh().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("A validade da CNH deve ser hoje ou uma data futura");
        }

        Usuario usuario = new Usuario();
        usuario.setNome(request.nome().trim());
        usuario.setEmail(email);
        usuario.setSenhaHash(passwordEncoder.encode(request.senha()));
        usuario.setPerfil(Perfil.CLIENTE);
        usuario.setAtivo(true);
        usuarios.save(usuario);

        Habilitacao habilitacao = new Habilitacao();
        habilitacao.setNumeroCnh(numeroCnh);
        habilitacao.setCategoria(request.categoriaCnh().toUpperCase(Locale.ROOT));
        habilitacao.setValidade(request.validadeCnh());

        Cliente cliente = new Cliente();
        cliente.setNome(request.nome().trim());
        cliente.setCpf(cpf);
        cliente.setTelefone(request.telefone());
        cliente.setEndereco(request.endereco());
        cliente.setHabilitacao(habilitacao);
        cliente.setUsuario(usuario);
        cliente.setAtivo(true);
        clientes.save(cliente);

        return resposta(usuario);
    }

    private AuthResponse resposta(Usuario usuario) {
        String nome = usuario.getNome();
        if (usuario.getPerfil() == Perfil.CLIENTE) {
            nome = clientes.findByUsuarioId(usuario.getId())
                    .map(Cliente::getNome)
                    .orElse(nome);
        }
        return new AuthResponse(jwtService.gerarToken(usuario.getEmail(), usuario.getPerfil()),
                "Bearer", jwtService.getExpiracaoSegundos(), UsuarioResponse.de(usuario, nome));
    }

    private static String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
