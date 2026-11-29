package br.edu.ifto.clinica.controller;

import br.edu.ifto.clinica.model.entity.Agenda;
import br.edu.ifto.clinica.model.entity.Medico;
import br.edu.ifto.clinica.model.repository.AgendaRepository;
import br.edu.ifto.clinica.model.repository.MedicoRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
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
     * Abre o formulário "Gerar horários", já preenchido com uma sugestão: de hoje até o fim do mês,
     * de segunda a sexta, das 8h às 12h. O usuário logado é entregue pelo Spring Security (@AuthenticationPrincipal)
     */
    @GetMapping("/form")
    public ModelAndView form(@AuthenticationPrincipal UserDetails usuarioLogado, ModelMap model) {
        LocalDate hoje = LocalDate.now();
        List<DayOfWeek> diasUteis = List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);

        preencheFormulario(model, usuarioLogado, null, hoje, YearMonth.from(hoje).atEndOfMonth(), diasUteis,
                LocalTime.of(8, 0), LocalTime.of(12, 0), null);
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
     * Cria de uma vez os horários de um período: em cada dia escolhido da semana, um horário a cada
     * "duração da consulta" do médico, do início ao fim da jornada.
     * Pula os horários que já passaram e os que o médico já tem, e informa quantos criou e quantos pulou.
     * Os campos chegam por @RequestParam (sem DTO), todos opcionais, para que a falta de um vire mensagem e não erro 400.
     * Quando o usuário logado é médico, os horários são sempre dele, mesmo que outro médico seja enviado
     */
    @PostMapping("/gerar")
    public ModelAndView gerar(@RequestParam(required = false) Long medico,
                              @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate dataInicio,
                              @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate dataFim,
                              @RequestParam(required = false) List<DayOfWeek> dias,
                              @RequestParam(required = false) @DateTimeFormat(pattern = "HH:mm") LocalTime horaInicio,
                              @RequestParam(required = false) @DateTimeFormat(pattern = "HH:mm") LocalTime horaFim,
                              @RequestParam(required = false) Double valor,
                              @AuthenticationPrincipal UserDetails usuarioLogado, ModelMap model, RedirectAttributes attributes) {

        Medico medicoLogado = medicoRepository.findByLogin(usuarioLogado.getUsername());
        Medico m;
        if(medicoLogado != null) {
            m = medicoLogado; // Se for um médico locago, o horário é para ele
        } else if(medico == null) {
            m = null; // Se o secretário ou admin não escolheu o médico
        } else {
            m = medicoRepository.findById(medico).orElse(null);
        }

        // Verificações antes de criar o calendário
        List<String> erros = new ArrayList<>();
        if(m == null)
            erros.add("Selecione um médico");

        if(dataInicio == null || dataFim == null)
            erros.add("Informe a data inicial e a final");
        else if(dataFim.isBefore(dataInicio))
            erros.add("A data final deve ser igual ou posterior à data inicial");
        else if(dataFim.isAfter(dataInicio.plusMonths(6)))
            erros.add("O período não pode ultrapassar de 6 meses");

        if(dias == null || dias.isEmpty())
            erros.add("Selecione pelo menos um dia da semana");

        if(horaInicio == null || horaFim == null)
            erros.add("Informe o horário inicial e o final");
        else if(horaInicio.isAfter(horaFim))
            erros.add("A hora de início deve ser anterior à final");

        if(valor != null && valor <=0)
            erros.add("O valor deve ser maior que zero");

        int criados =0, passados = 0, repetidos = 0;
        if(erros.isEmpty()){
            int duracao = m.getDuracaoConsulta();
            int inicio = horaInicio.toSecondOfDay() / 60; // transforma hora em minutos desde 0h (segundos/60) para facilitar os cálculos
            int fim = horaFim.toSecondOfDay() / 60;

            for(LocalDate dia = dataInicio; !dia.isAfter(dataFim); dia = dia.plusDays(1)){
                if(!dias.contains(dia.getDayOfWeek())) // Pula o dia da semana que a clínica não funciona (sábado e domingo, por exemplo)
                    continue;

                for(int minuto = inicio; minuto+duracao <= fim; minuto += duracao){
                    LocalTime horario = LocalTime.ofSecondOfDay(minuto * 60);

                    if(LocalDateTime.of(dia, horario).isBefore(LocalDateTime.now()))
                        passados++;
                    else if(agendaRepository.findByMedicoIdAndDataAndHorario(m.getId(), dia, horario) != null)
                        repetidos++;
                    else {
                        Agenda a = new Agenda();
                        a.setMedico(m);
                        a.setData(dia);
                        a.setHorario(horario);
                        a.setValor(valor != null ? valor : m.getValorConsulta());
                        a.setDuracao(duracao);
                        a.setSituacao(Agenda.Situacao.DISPONIVEL);
                        agendaRepository.save(a);
                        criados++;
                    }
                }
            }

            if(criados == 0)
                erros.add("Nenhum horário foi criado: "+repetidos+" já existiam e "+passados+" já passaram. Confira o período selecionado");
        }

        if(!erros.isEmpty()){ // Se houver erros, mostre todos de uma vez
            model.addAttribute("erros", erros);
            preencheFormulario(model, usuarioLogado, medico, dataInicio, dataFim, dias, horaInicio, horaFim, valor);
            return new ModelAndView("agenda/form", model);
        }

        String mensagem = criados + " horário(s) criado(s) para o(a) médico(a) " + m.getNome();
        if((repetidos + passados) > 0)
            mensagem += " (pulados: " + repetidos + " que já existiam e " + passados + " no passado)";

        attributes.addFlashAttribute("sucesso", mensagem);

        attributes.addAttribute("mes", YearMonth.from(dataInicio).toString());
        attributes.addAttribute("medico", m.getId());
        return new ModelAndView("redirect:/agenda/list", model); // Volta para o calendário com o mês atual e médico selecionado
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
     * Coloca no modelo os valores dos campos do formulário "Gerar horários". É usado ao abrir o formulário
     * (com a sugestão) e quando ele volta com erro (com o que foi digitado antes), para não repetir o código
     */
    private void preencheFormulario(ModelMap model, UserDetails usuarioLogado, Long medicoId, LocalDate dataInicio,
                                    LocalDate dataFim, List<DayOfWeek> dias, LocalTime horaInicio, LocalTime horaFim, Double valor) {

        Medico medicoLogado = medicoRepository.findByLogin(usuarioLogado.getUsername());
        if(medicoLogado != null)
            model.addAttribute("medicoLogado", medicoLogado); // Se for o próprio médico logado
        else
            model.addAttribute("medicos", medicoRepository.findAllByOrderByNome()); // Se for admin ou secretário

        Map<DayOfWeek, String> diasDaSemana = new LinkedHashMap<>();
        for(DayOfWeek d : DayOfWeek.values())
            diasDaSemana.put(d, d.getDisplayName(TextStyle.SHORT, new Locale("pt", "BR")));

        model.addAttribute("diasDaSemana", diasDaSemana);
        model.addAttribute("medico", medicoId);
        model.addAttribute("dataInicio", dataInicio);
        model.addAttribute("dataFim", dataFim);
        model.addAttribute("horaInicio", horaInicio);
        model.addAttribute("horaFim", horaFim);
        model.addAttribute("valor", valor);
        model.addAttribute("dias", dias != null ? dias : new ArrayList<DayOfWeek>());
    }
}
