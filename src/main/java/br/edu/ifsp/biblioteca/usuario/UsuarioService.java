package br.edu.ifsp.biblioteca.usuario;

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

    private static final int LIMITE_SENHA_EM_BYTES = 72;

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public UsuarioService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    public Usuario cadastrar(String nome, String email, String senha) {
        if (senhaExcedeLimite(senha)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "A senha deve ter até 72 bytes");
        }

        String emailNormalizado = email.toLowerCase(Locale.ROOT);
        String senhaHash = passwordEncoder.encode(senha);
        Usuario usuario = new Usuario(nome.strip(), emailNormalizado, senhaHash);

        return salvar(usuario);
    }

    public Usuario autenticar(String email, String senha) {
        if (senhaExcedeLimite(senha)) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "E-mail ou senha inválidos");
        }

        String emailNormalizado = email.toLowerCase(Locale.ROOT);

        Usuario usuario = usuarioRepository.findByEmail(emailNormalizado)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "E-mail ou senha inválidos"));

        boolean senhaCorreta = passwordEncoder.matches(senha, usuario.getSenhaHash());
        if (!senhaCorreta) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "E-mail ou senha inválidos");
        }

        return usuario;
    }

    private boolean senhaExcedeLimite(String senha) {
        int tamanhoEmBytes = senha.getBytes(StandardCharsets.UTF_8).length;
        return tamanhoEmBytes > LIMITE_SENHA_EM_BYTES;
    }

    public Usuario buscarUsuarioDaSessao(Long usuarioId) {
        boolean sessaoIdentificada = usuarioId != null;
        if (!sessaoIdentificada) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Faça login para continuar");
        }

        return usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Sessão inválida"));
    }

    public void exigirAdministrador(Long usuarioId) {
        Usuario usuario = buscarUsuarioDaSessao(usuarioId);
        boolean usuarioEhAdministrador = usuario.getPapel() == PapelUsuario.ADMIN;
        if (!usuarioEhAdministrador) {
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
        boolean contaJaEhAdministradora = usuario.getPapel() == PapelUsuario.ADMIN;
        if (contaJaEhAdministradora) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A conta já possui acesso administrativo");
        }
        usuario.tornarOperador();
        return usuarioRepository.save(usuario);
    }

    public void exigirOperadorOuAdmin(Long usuarioId) {
        PapelUsuario papel = buscarUsuarioDaSessao(usuarioId).getPapel();
        boolean podeAtenderNoBalcao = papel == PapelUsuario.OPERADOR || papel == PapelUsuario.ADMIN;
        if (!podeAtenderNoBalcao) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Apenas operadores e administradores podem realizar esta operação");
        }
    }
}