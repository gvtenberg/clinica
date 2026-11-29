package br.edu.ifto.clinica.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Informa ao menu (header.html) qual item deve aparecer destacado.
 * A anotação @ControllerAdvice aplica esta classe a todos os controllers, sem repetir código em cada um
 */
@ControllerAdvice
public class NavegacaoControllerAdvice {

    /**
     * O valor retornado é adicionado ao modelo de toda requisição com o nome "paginaAtual".
     * Como os fragmentos compartilham o modelo da página, o header.html também tem acesso a ele.
     * Os caminhos mais específicos são testados primeiro: "/agendamentos" também começa com "/agenda"
     */
    @ModelAttribute("paginaAtual")
    public String paginaAtual(HttpServletRequest request) {
        String caminho = request.getRequestURI();

        if(caminho.equals("/login")){
            return "login";
        }
        if(caminho.equals("/consultas/minhas")){
            return "minhas";
        }
        if(caminho.startsWith("/consultas")){
            return "consultas";
        }
        if(caminho.startsWith("/agendamentos")){
            return "agendamentos";
        }
        if(caminho.startsWith("/agenda")){
            return "agenda";
        }
        if(caminho.startsWith("/pacientes")){
            return "pacientes";
        }
        if(caminho.startsWith("/medicos")){
            return "medicos";
        }
        if(caminho.startsWith("/secretarios")){
            return "secretarios";
        }

        return "";
    }
}
