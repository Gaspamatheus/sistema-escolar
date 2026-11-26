package br.com.sistemaescolar.security;

import br.com.sistemaescolar.entity.Perfil;
import br.com.sistemaescolar.entity.Usuario;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/** Representação do usuário logado no contexto do Spring Security. */
public class UsuarioAutenticado implements UserDetails {

    private final Long id;
    private final String login;
    private final String nome;
    private final String senhaHash;
    private final Perfil perfil;
    private final boolean ativo;

    public UsuarioAutenticado(Usuario u) {
        this.id = u.getId();
        this.login = u.getLogin();
        this.nome = u.getNome();
        this.senhaHash = u.getSenhaHash();
        this.perfil = u.getPerfil();
        this.ativo = u.isAtivo();
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public Perfil getPerfil() {
        return perfil;
    }

    public boolean is(Perfil p) {
        return perfil == p;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + perfil.name()));
    }

    @Override
    public String getPassword() {
        return senhaHash;
    }

    @Override
    public String getUsername() {
        return login;
    }

    @Override
    public boolean isEnabled() {
        return ativo;
    }
}
