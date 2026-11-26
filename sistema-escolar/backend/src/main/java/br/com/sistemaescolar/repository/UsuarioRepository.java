package br.com.sistemaescolar.repository;

import br.com.sistemaescolar.entity.Perfil;
import br.com.sistemaescolar.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByLogin(String login);

    boolean existsByLoginIgnoreCase(String login);

    boolean existsByLoginIgnoreCaseAndIdNot(String login, Long id);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    boolean existsByPerfil(Perfil perfil);

    long countByPerfilAndAtivoTrue(Perfil perfil);

    List<Usuario> findByPerfilAndAtivoTrue(Perfil perfil);

    List<Usuario> findAllByOrderByNomeAsc();

    List<Usuario> findByPerfilOrderByNomeAsc(Perfil perfil);
}
