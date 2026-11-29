package br.edu.ifto.clinica.controller;

import br.edu.ifto.clinica.model.entity.*;
import br.edu.ifto.clinica.model.repository.AgendaRepository;
import br.edu.ifto.clinica.model.repository.AgendamentoRepository;
import br.edu.ifto.clinica.model.repository.MedicoRepository;
import br.edu.ifto.clinica.model.repository.PacienteRepository;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.ModelMap;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;

/**
 * Controller dos agendamentos.
 * O paciente agenda para si; o secretário e o administrador escolhem o paciente.
 * Confirmar e cancelar: o paciente só os seus e até 24h antes; o secretário e o administrador sempre.
 * O médico só vê os agendamentos nos seus horários.
 * @Transactional: o agendamento e a mudança de situação do horário são gravados juntos;
 * se algo falhar, nenhum dos dois é gravado
 */
@Transactional
@Controller
@RequestMapping("agendamentos")
public class AgendamentoController {

    private final AgendamentoRepository agendamentoRepository;
    private final AgendaRepository agendaRepository;
    private final PacienteRepository pacienteRepository;
    private final MedicoRepository medicoRepository;

    public AgendamentoController(AgendamentoRepository agendamentoRepository, AgendaRepository agendaRepository,
                                 PacienteRepository pacienteRepository, MedicoRepository medicoRepository) {
        this.agendamentoRepository = agendamentoRepository;
        this.agendaRepository = agendaRepository;
        this.pacienteRepository = pacienteRepository;
        this.medicoRepository = medicoRepository;
    }

    /**
     * @param idAgenda horário escolhido na lista de horários livres
     * @return tela de agendamento. O paciente logado já vem preenchido; o secretário e o administrador
     * recebem a lista de pacientes
     */
    @GetMapping("/form/{idAgenda}")
    public ModelAndView form(@PathVariable("idAgenda") Long idAgenda, @AuthenticationPrincipal UserDetails usuarioLogado, ModelMap model, RedirectAttributes attributes) {
        Agenda agenda = agendaRepository.findById(idAgenda).orElse(null);

        if(agenda == null || agenda.getSituacao() != Agenda.Situacao.DISPONIVEL){
            attributes.addFlashAttribute("erro", "Este horário não está mais livre");
            return new ModelAndView("redirect:/agenda/list");
        }

        Agendamento agendamento = new Agendamento();
        agendamento.setAgenda(agenda);

        Paciente pacienteLogado = pacienteRepository.findByLogin(usuarioLogado.getUsername());
        if(pacienteLogado != null){
            agendamento.setPaciente(pacienteLogado);
        } else {
            model.addAttribute("pacientes", pacienteRepository.findAll());
        }

        model.addAttribute("agendamento", agendamento);
        return new ModelAndView("agendamentos/form", model);
    }

    /**
     * Salva o agendamento e muda o horário para AGENDADO.
     * O paciente logado é sempre o dono do agendamento, mesmo que outro paciente seja enviado pelo formulário
     */
    @PostMapping("/save")
    public ModelAndView save(Agendamento agendamento, BindingResult result, @AuthenticationPrincipal UserDetails usuarioLogado, ModelMap model, RedirectAttributes attributes) {
        Agenda agenda = null;
        if(agendamento.getAgenda() != null && agendamento.getAgenda().getId() != null) // O formulário envia só o id do horário: busca o horário completo no banco
            agenda = agendaRepository.findById(agendamento.getAgenda().getId()).orElse(null);

        if(agenda == null){
            attributes.addFlashAttribute("erro", "Horário não encontrado");
            return new ModelAndView("redirect:/agenda/list");
        }
        agendamento.setAgenda(agenda);

        Paciente pacienteLogado = pacienteRepository.findByLogin(usuarioLogado.getUsername());
        Paciente paciente;

        if(pacienteLogado != null) {
            paciente = pacienteLogado; // O servidor ignora o paciente enviado pelo formulário e usa o paciente logado
        } else if(agendamento.getPaciente() == null || agendamento.getPaciente().getId() == null) {
            paciente = null; // O secretário ou o admin não escolheu o paciente no formulário
        } else {
            paciente = pacienteRepository.findById(agendamento.getPaciente().getId()).orElse(null);
        }
        agendamento.setPaciente(paciente);

        validaAgendamento(agendamento, result);

        if(result.hasErrors()) {
            if(pacienteLogado == null)
                model.addAttribute("pacientes", pacienteRepository.findAll());
            return new ModelAndView("agendamentos/form", model);
        }

        agendamento.setSituacao(Agendamento.Situacao.AGENDADO);
        agendamento.setConfirmado(false);
        agenda.setSituacao(Agenda.Situacao.AGENDADO); // O horário sai da lista de livres

        agendaRepository.save(agenda);
        agendamentoRepository.save(agendamento);
        attributes.addFlashAttribute("sucesso", "Agendamento de " + paciente.getNome() + " realizado com sucesso");
        return new ModelAndView("redirect:/agendamentos/list");
    }

    /**
     * @return agendamentos: o paciente vê os seus, o médico vê os dos seus horários e
     * o secretário e o administrador veem todos
     */
    @GetMapping("/list")
    public ModelAndView listar(@AuthenticationPrincipal UserDetails usuarioLogado, ModelMap model) {
        Paciente pacienteLogado = pacienteRepository.findByLogin(usuarioLogado.getUsername());
        Medico medicoLogado = medicoRepository.findByLogin(usuarioLogado.getUsername());

        if(pacienteLogado != null) {
            model.addAttribute("agendamentos", agendamentoRepository.findDoPaciente(pacienteLogado.getId()));
        } else if(medicoLogado != null) {
            model.addAttribute("agendamentos", agendamentoRepository.findDoMedico(medicoLogado.getId()));
        } else {
            model.addAttribute("agendamentos", agendamentoRepository.findTodos());
        }

        return new ModelAndView("agendamentos/list", model);
    }

    /**
     * Confirma a presença ("eu vou"). Por POST, como o cancelamento
     */
    @PostMapping("/confirmar/{id}")
    public ModelAndView confirmar(@PathVariable("id") Long id, @AuthenticationPrincipal UserDetails usuarioLogado, RedirectAttributes attributes) {
        Agendamento agendamento = agendamentoRepository.findById(id).orElse(null);
        String erro = verificaPermissao(agendamento, usuarioLogado);

        if(erro != null) {
            attributes.addFlashAttribute("erro", erro);
        } else {
            agendamento.setConfirmado(true);
            agendamentoRepository.save(agendamento);
            attributes.addFlashAttribute("sucesso", "Presença confirmada");
        }

        return new ModelAndView("redirect:/agendamentos/list");
    }

    /**
     * @return tela para informar o motivo do cancelamento
     */
    @GetMapping("/cancelar/{id}")
    public ModelAndView cancelarForm(@PathVariable("id") Long id, @AuthenticationPrincipal UserDetails usuarioLogado, ModelMap model, RedirectAttributes attributes) {
        Agendamento agendamento = agendamentoRepository.findById(id).orElse(null);
        String erro = verificaPermissao(agendamento, usuarioLogado);

        if(erro != null) {
            attributes.addFlashAttribute("erro", erro);
            return new ModelAndView("redirect:/agendamentos/list");
        }

        model.addAttribute("agendamento", agendamento);
        return new ModelAndView("agendamentos/cancelar", model);
    }

    /**
     * Cancela o agendamento e devolve o horário para a lista de livres.
     * O formulário envia só o id e o motivo; o agendamento completo é buscado no banco
     */
    @PostMapping("/cancelar")
    public ModelAndView cancelar(Agendamento dados, @AuthenticationPrincipal UserDetails usuarioLogado, RedirectAttributes attributes) {
        Agendamento agendamento = agendamentoRepository.findById(dados.getId()).orElse(null);
        String erro = verificaPermissao(agendamento, usuarioLogado);

        if(erro != null) {
            attributes.addFlashAttribute("erro", erro);
            return new ModelAndView("redirect:/agendamentos/list");
        }

        if(dados.getMotivoCancelamento() == null || dados.getMotivoCancelamento().isBlank()) {
            attributes.addFlashAttribute("erro", "Informe o motivo do cancelamento");
            return new ModelAndView("redirect:/agendamentos/cancelar/" + agendamento.getId());
        }

        agendamento.setSituacao(Agendamento.Situacao.CANCELADO);
        agendamento.setMotivoCancelamento(dados.getMotivoCancelamento().trim());
        agendamento.getAgenda().setSituacao(Agenda.Situacao.DISPONIVEL); // O horário volta a ficar livre

        agendaRepository.save(agendamento.getAgenda());
        agendamentoRepository.save(agendamento);
        attributes.addFlashAttribute("sucesso", "Agendamento cancelado. O horário voltou a ficar livre");
        return new ModelAndView("redirect:/agendamentos/list");
    }

    /**
     * Verificações que dependem do banco e da hora atual
     */
    private void validaAgendamento(Agendamento agendamento, BindingResult result) {
        Agenda agenda = agendamento.getAgenda();

        if(agenda.getSituacao() != Agenda.Situacao.DISPONIVEL)
            result.reject("horario.ocupado", "Este horário não está mais livre");

        if(LocalDateTime.of(agenda.getData(), agenda.getHorario()).isBefore(LocalDateTime.now()))
            result.reject("horario.passado", "Este horário já passou");

        if(agendamento.getPaciente() == null) {
            result.rejectValue("paciente.id", "paciente.obrigatorio", "Selecione um paciente");
            return;
        }

        if(!agendamentoRepository.findByPacienteIdAndSituacaoAndAgendaDataAndAgendaHorario(agendamento.getPaciente().getId(),
                Agendamento.Situacao.AGENDADO, agenda.getData(), agenda.getHorario()).isEmpty())
            result.rejectValue("paciente.id", "paciente.ocupado", "Este paciente já tem um agendamento nesta data e hora");
    }

    /**
     * Regras comuns a confirmar e cancelar
     * @return mensagem de erro, ou null quando a ação é permitida
     */
    private String verificaPermissao(Agendamento agendamento, UserDetails usuarioLogado) {
        if(agendamento == null)
            return "Agendamento não encontrado";

        if(agendamento.getSituacao() != Agendamento.Situacao.AGENDADO)
            return "Só é possível alterar agendamentos com a situação AGENDADO";

        Paciente pacienteLogado = pacienteRepository.findByLogin(usuarioLogado.getUsername());

        if(pacienteLogado != null) {
            if(!pacienteLogado.getId().equals(agendamento.getPaciente().getId()))
                return "Você só pode alterar os seus agendamentos";

            if(!agendamento.faltamMaisDe24h())
                return "Falta menos de 24 horas para a consulta: entre em contato com a secretaria";
        }

        return null; // Secretário e administrador: sempre permitido
    }
}
