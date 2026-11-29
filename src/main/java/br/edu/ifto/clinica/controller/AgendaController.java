package br.edu.ifto.clinica.controller;

import br.edu.ifto.clinica.model.entity.Agenda;
import br.edu.ifto.clinica.model.entity.Medico;
import br.edu.ifto.clinica.model.repository.AgendaRepository;
import br.edu.ifto.clinica.model.repository.MedicoRepository;
import jakarta.validation.Valid;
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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Controller dos horários da agenda.
 * O médico cadastra e exclui só os próprios horários; o secretário e o administrador
 * escolhem o médico. Todos os perfis veem os horários livres
 */
@Transactional
@Controller
@RequestMapping("agenda")
public class AgendaController {

    private final AgendaRepository agendaRepository;
    private final MedicoRepository medicoRepository;

    public AgendaController(AgendaRepository agendaRepository, MedicoRepository medicoRepository) {
        this.agendaRepository = agendaRepository;
        this.medicoRepository = medicoRepository;
    }

    /**
     * @param usuarioLogado usuário autenticado, entregue pelo Spring Security
     * @return formulário de cadastro de horário. Para o médico, já vem com ele e com o seu valor padrão;
     * para o secretário e o administrador, vem a lista de médicos
     */
    @GetMapping("/form")
    public ModelAndView form(Agenda agenda, @AuthenticationPrincipal UserDetails usuarioLogado, ModelMap model) {
        Medico medicoLogado = medicoRepository.findByLogin(usuarioLogado.getUsername());

        if (medicoLogado != null) {
            agenda.setMedico(medicoLogado);
            agenda.setValor(medicoLogado.getValorConsulta());
        } else {
            model.addAttribute("medicos", medicoRepository.findAll());
        }

        return new ModelAndView("agenda/form", model);
    }

    /**
     * @return horários livres de agora em diante: o médico vê só os seus; os demais perfis veem todos
     */
    @GetMapping("/list")
    public ModelAndView listar(@AuthenticationPrincipal UserDetails usuarioLogado, ModelMap model) {
        Medico medicoLogado = medicoRepository.findByLogin(usuarioLogado.getUsername());
        LocalDate hoje = LocalDate.now();
        LocalTime agora = LocalTime.now();

        if(medicoLogado != null) {
            model.addAttribute("horarios", agendaRepository.findFuturosDoMedico(medicoLogado.getId(), Agenda.Situacao.DISPONIVEL, hoje, agora));
        } else {
            model.addAttribute("horarios", agendaRepository.findFuturos(Agenda.Situacao.DISPONIVEL, hoje, agora));
        }

        return new ModelAndView("agenda/list", model);
    }

    /**
     * Salva um novo horário. O médico logado é sempre o dono do horário, mesmo que outro médico
     * seja enviado no formulário (alterado pelo F12, por exemplo).
     * Valor e duração são copiados do médico; o valor digitado, se houver, substitui o padrão
     */
    @PostMapping("/save")
    public ModelAndView save(@Valid Agenda agenda, BindingResult result, @AuthenticationPrincipal UserDetails usuarioLogado, ModelMap model, RedirectAttributes attributes) {
        Medico medicoLogado = medicoRepository.findByLogin(usuarioLogado.getUsername());
        Medico medico;

        if(medicoLogado != null) {
            medico = medicoLogado; // Se o usuário logado for o médico, a agenda é dele
        } else if(agenda.getMedico() == null || agenda.getMedico().getId() == null) {
            medico = null; // Se o secretário ou o Admin esquecer de escolher o médico no cadastro da agenda
        } else {
            medico = medicoRepository.findById(agenda.getMedico().getId()).orElse(null); // Pega id informado na edição da agenda e procura médico no banco
        }
        agenda.setMedico(medico); // Define o médico da agenda

        validaHorario(agenda, result);

        if(result.hasErrors()) {
            if(medicoLogado ==  null) {
                model.addAttribute("medicos", medicoRepository.findAll());
            }
            return new ModelAndView("agenda/form", model);
        }

        if(agenda.getValor() == null)
            agenda.setValor(medico.getValorConsulta()); // Se o campo valor foi deixado em branco, usa o valor padrão do médico

        agenda.setDuracao(medico.getDuracaoConsulta());
        agenda.setSituacao(Agenda.Situacao.DISPONIVEL);

        agendaRepository.save(agenda);
        attributes.addFlashAttribute("sucesso", "Horário do(a) médico(a) " + medico.getNome() + " cadastrado com sucesso!");
        return new ModelAndView("redirect:/agenda/list");
    }

    /**
     * Exclui um horário. Por POST, como os outros Excluir do projeto (exige o token CSRF)
     */
    @PostMapping("/remove/{id}") // POST: traz mais segurança
    public ModelAndView remove(@PathVariable("id") Long id, @AuthenticationPrincipal UserDetails usuarioLogado, RedirectAttributes attributes) {
        Agenda agenda = agendaRepository.findById(id).orElse(null);  // null quando o horário não existe

        if(agenda == null){
            attributes.addFlashAttribute("erro", "Horário não encontrado");
            return new ModelAndView("redirect:/agenda/list");
        }

        Medico medicoLogado = medicoRepository.findByLogin(usuarioLogado.getUsername());

        if(medicoLogado != null && !medicoLogado.getId().equals(agenda.getMedico().getId())) { // Médico tentando excluir a agenda de outro médico
            attributes.addFlashAttribute("erro", "Você só pode excluir os seus horários");
        } else if(agenda.getSituacao() != Agenda.Situacao.DISPONIVEL) {
            attributes.addFlashAttribute("erro", "Só é possível excluir horários sem consulta agendada");
        } else if(!agenda.getAgendamentos().isEmpty()) {
            attributes.addFlashAttribute("erro", "Este horário tem agendamentos cancelados no histórico e não pode ser excluído");
        } else {
            agendaRepository.delete(agenda);
            attributes.addFlashAttribute("sucesso", "Horário excluído com sucesso");
        }

        return new ModelAndView("redirect:/agenda/list");
    }

    /**
     * Verificações que dependem de outros dados (médico, hora atual, banco) e por isso
     * não cabem nas anotações da entidade
     */
    private void validaHorario(Agenda agenda, BindingResult result) {
        if (agenda.getMedico() == null) {
            result.rejectValue("medico.id", "medico.obrigatorio", "Selecione um médico");
            return;
        }

        if (agenda.getData() == null || agenda.getHorario() == null)
            return;   // As mensagens de @NotNull já foram geradas pelo @Valid

        if (LocalDateTime.of(agenda.getData(), agenda.getHorario()).isBefore(LocalDateTime.now()))
            result.rejectValue("horario", "horario.passado", "Não é possível cadastrar um horário no passado");

        if (agendaRepository.findByMedicoIdAndDataAndHorario(agenda.getMedico().getId(), agenda.getData(), agenda.getHorario()) != null)
            result.rejectValue("horario", "horario.duplicado", "Este médico já possui um horário nesta data e hora");
    }
}
