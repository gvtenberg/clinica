package br.edu.ifto.clinica.controller;

import br.edu.ifto.clinica.model.entity.Medico;
import br.edu.ifto.clinica.model.repository.MedicoRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Exibe a página de login, que também apresenta a clínica (médicos e especialidades vêm do banco).
 * O envio do formulário (POST /login) é tratado pelo próprio Spring Security
 */
@Controller
public class LoginController {

    private final MedicoRepository medicoRepository;

    public LoginController(MedicoRepository medicoRepository) {
        this.medicoRepository = medicoRepository;
    }

    @GetMapping("/login")
    public String login(ModelMap model) {
        model.addAttribute("medicos", medicoRepository.findAllByOrderByNome());
        model.addAttribute("especialidades", Medico.Especialidade.values());
        return "login";
    }
}
