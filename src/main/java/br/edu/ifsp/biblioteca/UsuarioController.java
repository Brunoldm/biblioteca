package br.edu.ifsp.biblioteca;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.PutMapping;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@RestController
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @PostMapping("/usuarios")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResposta cadastrar(@Valid @RequestBody CadastroUsuario dados) {
        Usuario usuario = usuarioService.cadastrar(
                dados.nome(), dados.email(), dados.senha());

        return new UsuarioResposta(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getPapel());
    }

    public record CadastroUsuario(
            @NotBlank @Size(max = 120) String nome,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 8) String senha
    ) {
    }

    public record UsuarioResposta(Long id, String nome, String email,
                                  PapelUsuario papel) {
    }

    @PostMapping(value = "/usuarios/login", consumes = "application/json")
    public UsuarioResposta login(@Valid @RequestBody LoginUsuario dados,
                                 HttpServletRequest request) {
        Usuario usuario = usuarioService.autenticar(dados.email(), dados.senha());

        HttpSession sessao = request.getSession();
        request.changeSessionId();
        sessao.setAttribute("usuarioId", usuario.getId());

        return paraResposta(usuario);
    }

    @PostMapping("/usuarios/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest request) {
        HttpSession sessao = request.getSession(false);
        if (sessao != null) {
            sessao.invalidate();
        }
    }

    @PutMapping("/usuarios/{id}/operador")
    public UsuarioResposta promoverOperador(
            @SessionAttribute(name = "usuarioId", required = false) Long sessao,
            @PathVariable Long id) {
        return paraResposta(usuarioService.promoverOperador(sessao, id));
    }

    @GetMapping("/usuarios/me")
    public UsuarioResposta consultarMeuUsuario(
            @SessionAttribute(name = "usuarioId", required = false) Long usuarioId) {

        if (usuarioId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Faça login para continuar");
        }

        return paraResposta(usuarioService.buscarUsuarioDaSessao(usuarioId));
    }

    private UsuarioResposta paraResposta(Usuario usuario) {
        return new UsuarioResposta(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getPapel());
    }

    public record LoginUsuario(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank String senha
    ) {
    }

    @PutMapping(value = "/usuarios/me", consumes = "application/json")
    public UsuarioResposta atualizarPerfil(
            @SessionAttribute(name = "usuarioId", required = false) Long usuarioId,
            @Valid @RequestBody AtualizacaoPerfil dados) {

        Usuario usuario = usuarioService.atualizarPerfil(
                usuarioId, dados.nome(), dados.email());

        return paraResposta(usuario);
    }

    public record AtualizacaoPerfil(
            @NotBlank @Size(max = 120) String nome,
            @NotBlank @Email @Size(max = 254) String email
    ) {
    }

    @GetMapping("/usuarios")
    public List<UsuarioResposta> listarUsuarios(
            @SessionAttribute(name = "usuarioId", required = false) Long usuarioId) {

        return usuarioService.listarUsuarios(usuarioId)
                .stream()
                .map(this::paraResposta)
                .toList();
    }
}