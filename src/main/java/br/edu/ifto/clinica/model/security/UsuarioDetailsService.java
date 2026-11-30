package br.edu.ifto.clinica.model.security;

import br.edu.ifto.clinica.model.entity.Perfil;
import br.edu.ifto.clinica.model.entity.PessoaFisica;
import br.edu.ifto.clinica.model.entity.Usuario;
import br.edu.ifto.clinica.model.repository.PessoaFisicaRepository;
import br.edu.ifto.clinica.model.repository.UsuarioRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Busca no banco a conta do usuário durante o login, para o Spring Security
 */
@Service
public class UsuarioDetailsService implements UserDetailsService {

    private final UsuarioRepository repository;
    private final PessoaFisicaRepository pessoaFisicaRepository;


    public UsuarioDetailsService(UsuarioRepository repository, PessoaFisicaRepository pessoaFisicaRepository) {
        this.repository = repository;
        this.pessoaFisicaRepository = pessoaFisicaRepository;
    }

    /**
     * Busca a conta pelo que foi digitado no login: primeiro como nome de usuário, depois como e-mail
     * e por fim como CPF (com ou sem pontos e traço). O admin, que não tem cadastro de pessoa, entra só pelo usuário.
     * Devolve sempre o nome de usuário verdadeiro (usuario.getUsuario()), por isso o resto do sistema,
     * que usa usuarioLogado.getUsername(), continua funcionando sem mudanças.
     * Converte os perfis em ROLE_ADMIN, ROLE_MEDICO, etc., que são usados pelo hasRole() da SecurityConfiguration.
     * Uma conta inativa não consegue entrar
     */
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String login) throws UsernameNotFoundException {
        login = login.trim();
        Usuario usuario = repository.findByUsuario(login);

        if (usuario == null) {
            PessoaFisica pessoa = pessoaFisicaRepository.findByEmailIgnoreCase(login);

            if(pessoa == null)
                pessoa = pessoaFisicaRepository.findByCpf(formataCpf(login));
            if(pessoa != null)
                usuario = pessoa.getUsuario();
        }

        if(usuario == null)
            throw new UsernameNotFoundException("Usuário não encontrado.");

        List<GrantedAuthority> authorities = new ArrayList<>();
        for (Perfil perfil : usuario.getPerfis()) {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + perfil.getNome()));
        }

        return User.withUsername(usuario.getUsuario())
                .password(usuario.getSenha())
                .authorities(authorities)
                .disabled(!usuario.isAtivo())
                .build();
    }

    /**
     * O CPF é gravado com pontos e traço (111.222.333-96). Se a pessoa digitou só os 11 números,
     * eles são colocados no mesmo formato. Qualquer outro texto volta como foi digitado
     */
    private String formataCpf(String login) {
        if (login.matches("\\d{11}"))
            return login.substring(0, 3) + "." + login.substring(3, 6) + "." + login.substring(6, 9) + "-" + login.substring(9);
        return login;
    }
}
