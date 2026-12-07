package br.edu.ifto.clinica.controller;

import br.edu.ifto.clinica.model.entity.Agenda;
import br.edu.ifto.clinica.model.entity.Agendamento;
import br.edu.ifto.clinica.model.entity.Medico;
import br.edu.ifto.clinica.model.repository.AgendaRepository;
import br.edu.ifto.clinica.model.repository.MedicoRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.GrantedAuthority;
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
     * Tela do calendário. Quem desenha o calendário é a biblioteca FullCalendar (JavaScript), que depois
     * busca os horários no método eventos. Aqui só são preparados os filtros e a data inicial.
     * Os parâmetros vêm da URL e são opcionais. O médico vê apenas a própria agenda, por isso não tem filtros
     */
    @GetMapping("/list")
    public ModelAndView listar(@RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate data,
                               @RequestParam(required = false) Medico.Especialidade especialidade,
                               @RequestParam(required = false) Long medico,
                               @RequestParam(required = false) Long remarcar,
                               @RequestParam(required = false) Long retorno,
                               @AuthenticationPrincipal UserDetails usuarioLogado, ModelMap model) {

        Medico medicoLogado = medicoRepository.findByLogin(usuarioLogado.getUsername());
        if(medicoLogado != null) {
            medico = medicoLogado.getId(); // O médico só vê a própria agenda, mesmo que outro id venha na URL
            especialidade = null;
        }

        List<Medico> medicos;
        if(especialidade == null)
            medicos = medicoRepository.findAllByOrderByNome();
        else
            medicos = medicoRepository.findByEspecialidadeOrderByNome(especialidade);

        model.addAttribute("data", data != null ? data : LocalDate.now());
        model.addAttribute("especialidade", especialidade);
        model.addAttribute("medico", medico);
        model.addAttribute("retorno", retorno); // Id da consulta cujo retorno está sendo marcado (null no uso normal)
        model.addAttribute("remarcar", remarcar); // Id do agendamento que está sendo remarcado (null no uso normal)
        model.addAttribute("especialidades", Medico.Especialidade.values());
        model.addAttribute("medicos", medicos);

        return new ModelAndView("agenda/list", model);
    }

    /**
     * Horários de um período em JSON, no formato de "evento" que o FullCalendar entende.
     * O FullCalendar chama este endereço sozinho sempre que muda o mês ou a semana na tela, enviando
     * start e end (ex.: 2026-11-30T00:00:00-03:00). Só a data (os 10 primeiros caracteres) interessa.
     * @ResponseBody faz o Spring devolver a lista convertida em JSON (pela biblioteca Jackson, que já vem
     * no Spring Boot), em vez de procurar uma página HTML.
     * Cada evento é um Map, e não a própria Agenda, para enviar só o necessário: a entidade levaria junto
     * o médico, que tem a lista de horários, que tem o médico... e o JSON não terminaria.
     * O paciente recebe só os horários livres. A equipe recebe também os agendados, com o nome do paciente
     */
    @GetMapping("/eventos")
    @ResponseBody
    public List<Map<String, Object>> eventos(@RequestParam String start, @RequestParam String end,
                                             @RequestParam(required = false) Medico.Especialidade especialidade,
                                             @RequestParam(required = false) Long medico,
                                             @AuthenticationPrincipal UserDetails usuarioLogado) { // https://fullcalendar.io/

        LocalDate inicio = LocalDate.parse(start.substring(0, 10));
        LocalDate fim = LocalDate.parse(end.substring(0, 10));

        Medico medicoLogado = medicoRepository.findByLogin(usuarioLogado.getUsername());
        if(medicoLogado != null) {
            medico = medicoLogado.getId();
            especialidade = null;
        }

        boolean equipe = false;
        for(GrantedAuthority perfl1 : usuarioLogado.getAuthorities())
            if(!perfl1.getAuthority().equals("ROLE_PACIENTE"))
                equipe = true; // se não for o paciente, então é um médico, admin ou secretário

        List<Map<String, Object>> eventos = new ArrayList<>();
        for(Agenda a : agendaRepository.findLivresDoPeriodo(Agenda.Situacao.DISPONIVEL, medico, especialidade, inicio, fim, LocalDate.now(), LocalTime.now()))
            eventos.add(evento(a, "Dr.(a) " + a.getMedico().getNome(), "#0f5c56"));

        if(equipe){
            for(Agenda a : agendaRepository.findDoPeriodo(Agenda.Situacao.AGENDADO, medico, especialidade, inicio, fim)){
                String paciente = "";

                for(Agendamento ag : a.getAgendamentos()){
                    if(ag.getSituacao() == Agendamento.Situacao.AGENDADO)
                        paciente = ag.getPaciente().getNome();
                }

                Map<String, Object> e = evento(a, "Agendado: " + paciente, "#4a6fa5");
                e.put("paciente", paciente);
                eventos.add(e);
            }
        }
        return eventos;
    }

    /**
     * Monta um evento do FullCalendar. Os nomes id, title, start, end e color são os que a biblioteca espera.
     * Os demais (medico, especialidade, valor, situacao) ela guarda em extendedProps, e a página os mostra na janela de detalhes
     */
    private Map<String, Object> evento(Agenda agenda, String titulo, String cor) {
        Map<String, Object> evento = new HashMap<>();
        evento.put("id", agenda.getId());
        evento.put("title", titulo);
        evento.put("start", LocalDateTime.of(agenda.getData(), agenda.getHorario()).toString()); // gera o formato 2026-11-29T018:00
        evento.put("end", LocalDateTime.of(agenda.getData(), agenda.getHorario()).plusMinutes(agenda.getDuracao()).toString());
        evento.put("color", cor);
        evento.put("medico", "Dr.(a) " + agenda.getMedico().getNome());
        evento.put("especialidade", agenda.getMedico().getEspecialidade().getDescricao());
        evento.put("valor", agenda.getValor());
        evento.put("situacao", agenda.getSituacao().toString());

        return evento;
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
                              @RequestParam(required = false) @DateTimeFormat(pattern = "HH:mm") LocalTime horaInicio2,
                              @RequestParam(required = false) @DateTimeFormat(pattern = "HH:mm") LocalTime horaFim2,
                              @RequestParam(required = false) Double valor,
                              @RequestParam(required = false) Integer duracaoConsulta,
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

        // Segundo turno (opcional, por exemplo a tarde): precisa de início e fim, depois do primeiro turno
        boolean doisTurnos = horaInicio2 != null || horaFim2 != null;
        if(doisTurnos) {
            if(horaInicio2 == null || horaFim2 == null)
                erros.add("Informe o início e o fim do segundo turno, ou deixe os dois em branco");
            else if(!horaInicio2.isBefore(horaFim2))
                erros.add("O início do segundo turno deve ser anterior ao fim");
            else if(horaFim != null && horaInicio2.isBefore(horaFim))
                erros.add("O segundo turno deve começar depois do fim do primeiro");
        }

        if(valor != null && valor <=0)
            erros.add("O valor deve ser maior que zero");

        if(duracaoConsulta != null && (duracaoConsulta < 5 || duracaoConsulta > 240))
            erros.add("A duração da consulta deve ficar entre 5 e 240 minutos");

        int criados =0, passados = 0, repetidos = 0;
        if(erros.isEmpty()){
            // A duração do formulário vale para estes horários (o médico pode atender tipos de consulta diferentes); em branco, usa a do médico
            int duracao = duracaoConsulta != null ? duracaoConsulta : m.getDuracaoConsulta();
            int inicio = horaInicio.toSecondOfDay() / 60; // transforma hora em minutos desde 0h (segundos/60) para facilitar os cálculos
            int fim = horaFim.toSecondOfDay() / 60;
            // Turnos do dia: {início, fim} em minutos. O segundo turno é opcional
            List<int[]> turnos = new ArrayList<>();
            turnos.add(new int[]{inicio, fim});
            if(doisTurnos)
                turnos.add(new int[]{horaInicio2.toSecondOfDay() / 60, horaFim2.toSecondOfDay() / 60});

            for(LocalDate dia = dataInicio; !dia.isAfter(dataFim); dia = dia.plusDays(1)){
                if(!dias.contains(dia.getDayOfWeek())) // Pula o dia da semana que a clínica não funciona (sábado e domingo, por exemplo)
                    continue;

                for(int[] turno : turnos)
                for(int minuto = turno[0]; minuto+duracao <= turno[1]; minuto += duracao){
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
            model.addAttribute("horaInicio2", horaInicio2);
            model.addAttribute("horaFim2", horaFim2);
            if(duracaoConsulta != null)
                model.addAttribute("duracao", duracaoConsulta);
            return new ModelAndView("agenda/form", model);
        }

        String mensagem = criados + " horário(s) criado(s) para o(a) Dr.(a) " + m.getNome();
        if((repetidos + passados) > 0)
            mensagem += " (pulados: " + repetidos + " que já existiam e " + passados + " no passado)";

        attributes.addFlashAttribute("sucesso", mensagem);

        attributes.addAttribute("data", dataInicio.toString());
        attributes.addAttribute("medico", m.getId());
        return new ModelAndView("redirect:/agenda/list"); // Volta para o calendário com o mês atual e médico selecionado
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

        // addAttribute (sem Flash) coloca o valor na URL: o calendário volta a abrir na data do horário excluído
        attributes.addAttribute("data", agenda.getData().toString()); // toString() gera 2026-12-03, o formato lido pelo @DateTimeFormat

        return new ModelAndView("redirect:/agenda/list");
    }

    /**
     * Remove de uma vez os horários LIVRES de um período (folga, férias), do médico escolhido (o médico logado só os seus).
     * Horários agendados não são tocados, e os livres com histórico de cancelamento ficam (não podem ser excluídos)
     */
    @PostMapping("/remover-periodo")
    public ModelAndView removerPeriodo(@RequestParam(required = false) Long medico,
                                       @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate de,
                                       @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate ate,
                                       @AuthenticationPrincipal UserDetails usuarioLogado, RedirectAttributes attributes) {
        Medico medicoLogado = medicoRepository.findByLogin(usuarioLogado.getUsername());
        Medico m = (medicoLogado != null) ? medicoLogado : (medico == null ? null : medicoRepository.findById(medico).orElse(null));

        if(m == null || de == null || ate == null || ate.isBefore(de) || ate.isAfter(de.plusMonths(6))) {
            attributes.addFlashAttribute("erro", "Informe o médico e um período válido (até 6 meses) para remover os horários livres");
            return new ModelAndView("redirect:/agenda/form");
        }

        int removidos = 0, mantidos = 0;
        for(Agenda a : agendaRepository.findLivresDoPeriodo(Agenda.Situacao.DISPONIVEL, m.getId(), null, de, ate, LocalDate.now(), LocalTime.now())) {
            if(a.getAgendamentos().isEmpty()) {
                agendaRepository.delete(a);
                removidos++;
            } else
                mantidos++;
        }

        attributes.addFlashAttribute("sucesso", removidos + " horário(s) livre(s) removido(s) de Dr.(a) " + m.getNome()
                + (mantidos > 0 ? " (" + mantidos + " mantido(s) por terem histórico de cancelamento)" : ""));
        attributes.addAttribute("data", de.toString());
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

        // Médico logado: valor e duração já vêm preenchidos com os dele. Secretário e admin: o JavaScript preenche ao escolher o médico
        if(medicoLogado != null) {
            if(valor == null)
                valor = medicoLogado.getValorConsulta();
            model.addAttribute("duracao", medicoLogado.getDuracaoConsulta());
        }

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
