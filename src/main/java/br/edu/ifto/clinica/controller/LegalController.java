package br.edu.ifto.clinica.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Páginas públicas de informação: Política de Privacidade, Termos de uso e Contato (endereço da clínica)
 */
@Controller
public class LegalController {

    @GetMapping("/privacidade")
    public String privacidade() {
        return "legal/privacidade";
    }

    @GetMapping("/termos")
    public String termos() {
        return "legal/termos";
    }

    @GetMapping("/contato")
    public String contato() {
        return "legal/contato";
    }
}
