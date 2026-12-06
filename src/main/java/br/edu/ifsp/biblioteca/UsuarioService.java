package br.edu.ifsp.biblioteca;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public UsuarioService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    public Usuario cadastrar(String nome, String email, String senha) {
        if (senha.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "A senha deve ter até 72 bytes");
        }

        String emailNormalizado = email.toLowerCase(Locale.ROOT);
        String senhaHash = passwordEncoder.encode(senha);
        Usuario usuario = new Usuario(nome.strip(), emailNormalizado, senhaHash);

        try {
            return usuarioRepository.saveAndFlush(usuario);
        } catch (DataIntegrityViolationException erro) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "E-mail já cadastrado", erro);
        }
    }

    public Usuario autenticar(String email, String senha) {
        if (senha.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "E-mail ou senha inválidos");
        }

        String emailNormalizado = email.toLowerCase(Locale.ROOT);

        Usuario usuario = usuarioRepository.findByEmail(emailNormalizado)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "E-mail ou senha inválidos"));

        if (!passwordEncoder.matches(senha, usuario.getSenhaHash())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "E-mail ou senha inválidos");
        }

        return usuario;
    }

    public Usuario buscarUsuarioDaSessao(Long usuarioId) {
        if (usuarioId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Faça login para continuar");
        }

        return usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Sessão inválida"));
    }

    public void exigirAdministrador(Long usuarioId) {
        if (usuarioId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Faça login para continuar");
        }

        Usuario usuario = buscarUsuarioDaSessao(usuarioId);

        if (usuario.getPapel() != PapelUsuario.ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Apenas administradores podem realizar esta operação");
        }
    }

    public Usuario atualizarPerfil(Long usuarioId, String nome, String email) {
        Usuario usuario = buscarUsuarioDaSessao(usuarioId);
        usuario.atualizarPerfil(nome.strip(), email.toLowerCase(Locale.ROOT));
        return salvar(usuario);
    }

    private Usuario salvar(Usuario usuario) {
        try {
            return usuarioRepository.saveAndFlush(usuario);
        } catch (DataIntegrityViolationException erro) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "E-mail já cadastrado", erro);
        }
    }

    public List<Usuario> listarUsuarios(Long usuarioId) {
        exigirAdministrador(usuarioId);
        return usuarioRepository.findAll();
    }

    public Usuario promoverOperador(Long sessaoId, Long usuarioId) {
        exigirAdministrador(sessaoId);
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));
        if (usuario.getPapel() == PapelUsuario.ADMIN) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A conta já possui acesso administrativo");
        }
        usuario.tornarOperador();
        return usuarioRepository.save(usuario);
    }

    public void exigirOperadorOuAdmin(Long usuarioId) {
        PapelUsuario papel = buscarUsuarioDaSessao(usuarioId).getPapel();

        if (papel != PapelUsuario.OPERADOR && papel != PapelUsuario.ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Apenas operadores e administradores podem realizar esta operação");
        }
    }
}