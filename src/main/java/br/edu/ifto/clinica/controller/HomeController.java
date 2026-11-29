package br.edu.ifto.clinica.controller;

import br.edu.ifto.clinica.model.entity.Agendamento;
import br.edu.ifto.clinica.model.entity.Medico;
import br.edu.ifto.clinica.model.entity.Paciente;
import br.edu.ifto.clinica.model.repository.AgendamentoRepository;
import br.edu.ifto.clinica.model.repository.MedicoRepository;
import br.edu.ifto.clinica.model.repository.PacienteRepository;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.servlet.ModelAndView;

import java.time.LocalDate;

/**
 * Página inicial. Antes era apenas uma view registrada na ConfiguracaoSpringMvc e agora exibe
 * os agendamentos de acordo com o perfil do usuário logado.
 * O paciente vê os seus próximos agendamentos, o médico vê os seus agendamentos do dia,
 * e o secretário e o administrador veem todos os agendamentos do dia
 */
@Controller
public class HomeController {

    private final AgendamentoRepository agendamentoRepository;
    private final PacienteRepository pacienteRepository;
    private final MedicoRepository medicoRepository;

    public HomeController(AgendamentoRepository agendamentoRepository, PacienteRepository pacienteRepository, MedicoRepository medicoRepository) {
        this.agendamentoRepository = agendamentoRepository;
        this.pacienteRepository = pacienteRepository;
        this.medicoRepository = medicoRepository;
    }

    /**
     * Busca os agendamentos da página inicial. Os cancelados não são exibidos
     */
    @GetMapping("/")
    public ModelAndView home(@AuthenticationPrincipal UserDetails usuarioLogado, ModelMap model) {
        LocalDate hoje = LocalDate.now();
        Paciente pacienteLogado = pacienteRepository.findByLogin(usuarioLogado.getUsername());
        Medico medicoLogado = medicoRepository.findByLogin(usuarioLogado.getUsername());

        if(pacienteLogado != null) {
            model.addAttribute("agendamentos", agendamentoRepository.findByPacienteIdAndSituacaoAndAgendaDataGreaterThanEqualOrderByAgendaDataAscAgendaHorarioAsc(
                    pacienteLogado.getId(), Agendamento.Situacao.AGENDADO, hoje));
        } else if(medicoLogado != null) {
            model.addAttribute("agendamentos", agendamentoRepository.findByAgendaMedicoIdAndAgendaDataAndSituacaoNotOrderByAgendaHorario(
                    medicoLogado.getId(), hoje, Agendamento.Situacao.CANCELADO));
        } else {
            model.addAttribute("agendamentos", agendamentoRepository.findByAgendaDataAndSituacaoNotOrderByAgendaHorario(
                    hoje, Agendamento.Situacao.CANCELADO));
        }

        return new ModelAndView("home", model);
    }
}