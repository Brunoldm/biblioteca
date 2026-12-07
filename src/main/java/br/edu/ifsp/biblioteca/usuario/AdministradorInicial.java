package br.edu.ifsp.biblioteca.usuario;

import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class AdministradorInicial implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final String email;

    public AdministradorInicial(
            UsuarioRepository usuarioRepository,
            @Value("${biblioteca.admin.email:}") String email) {
        this.usuarioRepository = usuarioRepository;
        this.email = email;
    }

    @Override
    public void run(String... args) {
        boolean emailDeAdministradorConfigurado = !email.isBlank();
        if (!emailDeAdministradorConfigurado) {
            return;
        }

        String emailNormalizado = email.strip().toLowerCase(Locale.ROOT);

        Usuario usuario = usuarioRepository.findByEmail(emailNormalizado)
                .orElseThrow(() -> new IllegalStateException(
                        "Cadastre a conta administrativa antes de iniciar a aplicação."));

        usuario.tornarAdministrador();
        usuarioRepository.save(usuario);
    }
}