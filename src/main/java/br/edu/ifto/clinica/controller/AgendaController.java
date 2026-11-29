package br.edu.ifto.clinica.controller;

import br.edu.ifto.clinica.model.entity.Agenda;
import br.edu.ifto.clinica.model.entity.Medico;
import br.edu.ifto.clinica.model.repository.AgendaRepository;
import br.edu.ifto.clinica.model.repository.MedicoRepository;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.ModelMap;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Cadastro, listagem e exclusão dos horários da agenda.
 * O médico gerencia apenas os próprios horários, enquanto o secretário e o administrador
 * escolhem o médico. Todos os perfis podem ver os horários livres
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
     * Abre o formulário de cadastro de horário. O usuário logado é entregue pelo Spring Security
     * (@AuthenticationPrincipal). Para o médico, o formulário já vem com o seu nome e o seu valor padrão.
     * Para o secretário e o administrador, vem a lista de médicos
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
     * Calendário do mês com os horários livres. Os parâmetros vêm da URL (?mes=2026-12&dia=2026-12-03...)
     * e são opcionais (required = false). Sem o mês, mostra o mês atual.
     * O médico vê apenas os seus horários. Os demais perfis podem filtrar por especialidade e médico
     */
    @GetMapping("/list")
    public ModelAndView listar(@RequestParam(required = false) YearMonth mes,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dia,
                               @RequestParam(required = false) Medico.Especialidade especialidade,
                               @RequestParam(required = false) Long medico,
                               @AuthenticationPrincipal UserDetails usuarioLogado, ModelMap model) {
        Medico medicoLogado = medicoRepository.findByLogin(usuarioLogado.getUsername());
        if(medicoLogado != null) {
            medico = medicoLogado.getId(); // O médico só vê a própria agenda, mesmo que outro id venha na URL
            especialidade = null;
        }

        YearMonth mesAtual = YearMonth.now();
        if(mes == null || mes.isBefore(mesAtual))
            mes = mesAtual; // Meses passados não têm horários livres

        List<Agenda> horarios = agendaRepository.findLivresDoPeriodo(Agenda.Situacao.DISPONIVEL, medico, especialidade,
                mes.atDay(1), mes.atEndOfMonth(), LocalDate.now(), LocalTime.now());

        // Quantidade de horários livres em cada dia, para mostrar no calendário
        Map<LocalDate, Integer> vagasPorDia = new HashMap<>();
        for(Agenda a : horarios)
            vagasPorDia.put(a.getData(), vagasPorDia.getOrDefault(a.getData(), 0) + 1);

        // Semanas do calendário, de domingo a sábado. A primeira começa no domingo anterior ao dia 1,
        // por isso pode ter dias do mês anterior (e a última, do mês seguinte)
        LocalDate inicio = mes.atDay(1).minusDays(mes.atDay(1).getDayOfWeek().getValue() % 7);
        List<List<LocalDate>> semanas = new ArrayList<>();
        for(LocalDate d = inicio; !d.isAfter(mes.atEndOfMonth()); ) {
            List<LocalDate> semana = new ArrayList<>();
            for(int i = 0; i < 7; i++) {
                semana.add(d);
                d = d.plusDays(1);
            }
            semanas.add(semana);
        }

        // Horários do dia escolhido, agrupados por médico. O LinkedHashMap mantém a ordem da busca (nome do médico)
        Map<Medico, List<Agenda>> horariosDoDia = new LinkedHashMap<>();
        if(dia != null)
            for(Agenda a : horarios)
                if(a.getData().equals(dia))
                    horariosDoDia.computeIfAbsent(a.getMedico(), m -> new ArrayList<>()).add(a);

        model.addAttribute("mes", mes);
        model.addAttribute("mesAtual", mesAtual);
        model.addAttribute("nomeMes", mes.format(DateTimeFormatter.ofPattern("MMMM 'de' yyyy", new Locale("pt", "BR"))));
        model.addAttribute("dia", dia);
        model.addAttribute("hoje", LocalDate.now());
        model.addAttribute("semanas", semanas);
        model.addAttribute("vagasPorDia", vagasPorDia);
        model.addAttribute("horariosDoDia", horariosDoDia);
        model.addAttribute("especialidade", especialidade);
        model.addAttribute("medico", medico);
        model.addAttribute("especialidades", Medico.Especialidade.values());
        model.addAttribute("medicos", especialidade == null ? medicoRepository.findAllByOrderByNome()
                : medicoRepository.findByEspecialidadeOrderByNome(especialidade));

        return new ModelAndView("agenda/list", model);
    }

    /**
     * Salva um novo horário. Quando o usuário logado é médico, o horário é sempre dele, mesmo que
     * outro médico seja enviado no formulário (por exemplo, alterando a página pelo F12).
     * A duração é copiada do médico. O valor também, a menos que outro tenha sido digitado
     */
    @PostMapping("/save")
    public ModelAndView save(@Valid Agenda agenda, BindingResult result, @AuthenticationPrincipal UserDetails usuarioLogado, ModelMap model, RedirectAttributes attributes) {
        Medico medicoLogado = medicoRepository.findByLogin(usuarioLogado.getUsername());
        Medico medico;

        if(medicoLogado != null) {
            medico = medicoLogado; // Se o usuário logado for médico, o horário é dele
        } else if(agenda.getMedico() == null || agenda.getMedico().getId() == null) {
            medico = null; // O secretário ou o administrador não escolheu o médico no formulário
        } else {
            medico = medicoRepository.findById(agenda.getMedico().getId()).orElse(null); // Busca no banco o médico escolhido no formulário
        }
        agenda.setMedico(medico); // Define o médico do horário

        validaHorario(agenda, result);

        if(result.hasErrors()) {
            if(medicoLogado ==  null) {
                model.addAttribute("medicos", medicoRepository.findAll());
            }
            return new ModelAndView("agenda/form", model);
        }

        if(agenda.getValor() == null)
            agenda.setValor(medico.getValorConsulta()); // Se o campo valor ficou em branco, usa o valor padrão do médico

        agenda.setDuracao(medico.getDuracaoConsulta());
        agenda.setSituacao(Agenda.Situacao.DISPONIVEL);

        agendaRepository.save(agenda);
        attributes.addFlashAttribute("sucesso", "Horário do(a) médico(a) " + medico.getNome() + " cadastrado com sucesso!");
        return new ModelAndView("redirect:/agenda/list");
    }

    /**
     * Exclui um horário livre e sem histórico de agendamentos. O médico só exclui os seus.
     * Usa POST, como as demais exclusões do sistema, para exigir o token CSRF
     */
    @PostMapping("/remove/{id}") // POST é mais seguro que GET para alterar dados
    public ModelAndView remove(@PathVariable("id") Long id, @AuthenticationPrincipal UserDetails usuarioLogado, RedirectAttributes attributes) {
        Agenda agenda = agendaRepository.findById(id).orElse(null); // Retorna null quando o horário não existe

        if(agenda == null){
            attributes.addFlashAttribute("erro", "Horário não encontrado");
            return new ModelAndView("redirect:/agenda/list");
        }

        Medico medicoLogado = medicoRepository.findByLogin(usuarioLogado.getUsername());

        if(medicoLogado != null && !medicoLogado.getId().equals(agenda.getMedico().getId())) { // Médico tentando excluir o horário de outro médico
            attributes.addFlashAttribute("erro", "Você só pode excluir os seus horários");
        } else if(agenda.getSituacao() != Agenda.Situacao.DISPONIVEL) {
            attributes.addFlashAttribute("erro", "Só é possível excluir horários sem consulta agendada");
        } else if(!agenda.getAgendamentos().isEmpty()) {
            attributes.addFlashAttribute("erro", "Este horário tem agendamentos cancelados no histórico e não pode ser excluído");
        } else {
            agendaRepository.delete(agenda);
            attributes.addFlashAttribute("sucesso", "Horário excluído com sucesso");
        }

        // addAttribute (sem Flash) coloca os valores na URL: volta ao calendário no mês e no dia do horário
        attributes.addAttribute("mes", YearMonth.from(agenda.getData()).toString());
        attributes.addAttribute("dia", agenda.getData().toString()); // toString() gera 2026-12-03, o formato lido pelo @DateTimeFormat

        return new ModelAndView("redirect:/agenda/list");
    }

    /**
     * Verificações que dependem de outros dados (médico, hora atual e banco) e por isso
     * não podem ser feitas pelas anotações da entidade
     */
    private void validaHorario(Agenda agenda, BindingResult result) {
        if (agenda.getMedico() == null) {
            result.rejectValue("medico.id", "medico.obrigatorio", "Selecione um médico");
            return;
        }

        if (agenda.getData() == null || agenda.getHorario() == null)
            return; // As mensagens de @NotNull já foram geradas pelo @Valid

        if (LocalDateTime.of(agenda.getData(), agenda.getHorario()).isBefore(LocalDateTime.now()))
            result.rejectValue("horario", "horario.passado", "Não é possível cadastrar um horário no passado");

        if (agendaRepository.findByMedicoIdAndDataAndHorario(agenda.getMedico().getId(), agenda.getData(), agenda.getHorario()) != null)
            result.rejectValue("horario", "horario.duplicado", "Este médico já possui um horário nesta data e hora");
    }
}
