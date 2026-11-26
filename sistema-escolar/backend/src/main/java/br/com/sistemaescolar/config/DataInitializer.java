package br.com.sistemaescolar.config;

import br.com.sistemaescolar.entity.Perfil;
import br.com.sistemaescolar.entity.Usuario;
import br.com.sistemaescolar.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cria o primeiro administrador quando o banco ainda não possui nenhum usuário com perfil ADMIN.
 * Todos os demais cadastros são feitos pelo próprio sistema.
 */
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties props;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (usuarioRepository.existsByPerfil(Perfil.ADMIN)) {
            return;
        }
        String senha = props.getAdmin().getSenhaInicial();
        if (senha == null || senha.isBlank()) {
            log.warn("Nenhum administrador cadastrado e app.admin.senha-inicial não definida: administrador não criado.");
            return;
        }
        Usuario admin = new Usuario();
        admin.setNome(props.getAdmin().getNome());
        admin.setLogin(props.getAdmin().getLogin());
        admin.setSenhaHash(passwordEncoder.encode(senha));
        admin.setPerfil(Perfil.ADMIN);
        admin.setAtivo(true);
        usuarioRepository.save(admin);
        log.warn("Administrador inicial criado (login: '{}'). Altere a senha no primeiro acesso.", admin.getLogin());
    }
}
