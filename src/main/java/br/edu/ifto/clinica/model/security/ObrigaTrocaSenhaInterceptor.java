package br.edu.ifto.clinica.model.security;

import br.edu.ifto.clinica.model.entity.Usuario;
import br.edu.ifto.clinica.model.repository.UsuarioRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Depois que a clínica redefine a senha de alguém (senha temporária), essa pessoa só consegue usar a tela de troca de senha
 * até criar uma nova. Todas as outras páginas levam para /trocar-senha
 */
@Component
public class ObrigaTrocaSenhaInterceptor implements HandlerInterceptor {

    private final UsuarioRepository usuarioRepository;

    public ObrigaTrocaSenhaInterceptor(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String caminho = request.getRequestURI();
        if(caminho.startsWith("/trocar-senha") || caminho.startsWith("/logout") || caminho.startsWith("/error")
                || caminho.startsWith("/css/") || caminho.startsWith("/js/") || caminho.startsWith("/images/"))
            return true;

        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if(autenticacao == null || !autenticacao.isAuthenticated() || autenticacao instanceof AnonymousAuthenticationToken)
            return true;

        Usuario usuario = usuarioRepository.findByUsuario(autenticacao.getName());
        if(usuario != null && usuario.isTrocarSenha()) {
            response.sendRedirect("/trocar-senha");
            return false;
        }
        return true;
    }
}
