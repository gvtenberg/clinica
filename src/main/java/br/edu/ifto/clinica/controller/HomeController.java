package br.edu.ifto.clinica.controller;

import br.edu.ifto.clinica.model.entity.Agenda;
import br.edu.ifto.clinica.model.entity.Agendamento;
import br.edu.ifto.clinica.model.entity.Consulta;
import br.edu.ifto.clinica.model.entity.Medico;
import br.edu.ifto.clinica.model.entity.Paciente;
import br.edu.ifto.clinica.model.repository.AgendaRepository;
import br.edu.ifto.clinica.model.repository.AgendamentoRepository;
import br.edu.ifto.clinica.model.repository.MedicoRepository;
import br.edu.ifto.clinica.model.repository.PacienteRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Página inicial de cada perfil.
 * O paciente vê o próximo agendamento em destaque, os seguintes e uma sugestão de horário livre.
 * O médico (só os seus) e o secretário (todos os médicos) veem a Agenda do dia, com navegação de dia,
 * filtros (situação, médico, paciente) e ordenação por coluna. Tudo vem pela URL
 */
@Controller
public class HomeController {

    private final AgendamentoRepository agendamentoRepository;
    private final AgendaRepository agendaRepository;
    private final PacienteRepository pacienteRepository;
    private final MedicoRepository medicoRepository;

    public HomeController(AgendamentoRepository agendamentoRepository, AgendaRepository agendaRepository,
                          PacienteRepository pacienteRepository, MedicoRepository medicoRepository) {
        this.agendamentoRepository = agendamentoRepository;
        this.agendaRepository = agendaRepository;
        this.pacienteRepository = pacienteRepository;
        this.medicoRepository = medicoRepository;
    }

    @GetMapping("/")
    public ModelAndView home(@AuthenticationPrincipal UserDetails usuarioLogado, ModelMap model,
                             @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate dia,
                             @RequestParam(required = false) String situacao,
                             @RequestParam(required = false) Long medico,
                             @RequestParam(required = false) String busca,
                             @RequestParam(required = false) String ordem,
                             @RequestParam(required = false) String dir,
                             @RequestParam(defaultValue = "0") int page,
                             @RequestParam(required = false) Integer tam) {
        LocalDate hoje = LocalDate.now();
        Paciente pacienteLogado = pacienteRepository.findByLogin(usuarioLogado.getUsername());
        Medico medicoLogado = medicoRepository.findByLogin(usuarioLogado.getUsername());

        if(pacienteLogado != null)
            homeDoPaciente(pacienteLogado, hoje, model);
        else
            agendaDoDia(medicoLogado, hoje, dia, situacao, medico, busca, ordem, dir, page, tam, model);

        return new ModelAndView("home", model);
    }

    /**
     * Próximo agendamento em destaque, os seguintes, e um horário livre sugerido:
     * o primeiro livre do último médico que o atendeu ou, sem histórico, o primeiro livre de qualquer médico
     */
    private void homeDoPaciente(Paciente paciente, LocalDate hoje, ModelMap model) {
        List<Agendamento> proximos = agendamentoRepository.findByPacienteIdAndSituacaoAndAgendaDataGreaterThanEqualOrderByAgendaDataAscAgendaHorarioAsc(
                paciente.getId(), Agendamento.Situacao.AGENDADO, hoje);

        if(!proximos.isEmpty()) {
            Agendamento primeiro = proximos.get(0);
            long dias = ChronoUnit.DAYS.between(hoje, primeiro.getAgenda().getData());
            model.addAttribute("proximo", primeiro);
            model.addAttribute("faltam", dias == 0 ? "É hoje" : dias == 1 ? "É amanhã" : "Faltam " + dias + " dias");
            model.addAttribute("seguintes", proximos.subList(1, proximos.size()));
        }

        // Último médico que atendeu o paciente (a lista vem do mais antigo ao mais novo)
        Medico ultimoMedico = null;
        for(Agendamento a : agendamentoRepository.findByPacienteIdOrderByAgendaDataAscAgendaHorarioAsc(paciente.getId()))
            if(a.getSituacao() == Agendamento.Situacao.REALIZADO)
                ultimoMedico = a.getAgenda().getMedico();

        List<Agenda> livres = List.of();
        if(ultimoMedico != null)
            livres = agendaRepository.findLivresDoPeriodo(Agenda.Situacao.DISPONIVEL, ultimoMedico.getId(), null,
                    hoje, hoje.plusDays(60), hoje, LocalTime.now());
        if(livres.isEmpty())
            livres = agendaRepository.findLivresDoPeriodo(Agenda.Situacao.DISPONIVEL, null, null,
                    hoje, hoje.plusDays(60), hoje, LocalTime.now());

        // Consultas que ainda podem ter retorno (até 30 dias depois, sem retorno marcado)
        model.addAttribute("retornosPendentes", pacienteRepository.findConsultasById(paciente.getId()).stream()
                .filter(c -> c.isRetornoDisponivel())
                .sorted(Comparator.comparing(Consulta::getPrazoRetorno)).toList()); // Prazo mais próximo primeiro

        model.addAttribute("ultimoMedico", ultimoMedico);
        model.addAttribute("sugestao", livres.isEmpty() ? null : livres.get(0));
    }

    /**
     * Agenda do dia do médico ou da equipe. A lista base (médico, paciente) alimenta os cartões de resumo;
     * depois vem o filtro de situação (cartão clicado) e a ordenação. O servidor confere cada parâmetro
     */
    private void agendaDoDia(Medico medicoLogado, LocalDate hoje, LocalDate dia, String situacao, Long medico,
                             String busca, String ordem, String dir, int page, Integer tam, ModelMap model) {
        LocalDate data = (dia != null) ? dia : hoje;
        // Padrão: o médico vê quem já chegou e espera atendimento; a equipe vê as próximas consultas.
        // "Próximas" = tudo o que ainda falta no dia (agendados, quem chegou e quem está em consulta). Em um dia que já passou mostra todas
        String padrao = "proximas";
        String sit = situacao != null && List.of("proximas", "atrasados", "naoconfirmado", "chegaram", "emconsulta", "atendidas", "faltou", "cancelados", "todos").contains(situacao) ? situacao : padrao;
        if(sit.equals("proximas") && data.isBefore(hoje) && situacao == null)
            sit = "todos";
        final String filtro = sit;
        String col = ordem != null && List.of("hora", "medico", "paciente", "situacao").contains(ordem) ? ordem : "hora";
        boolean desc = "desc".equals(dir);
        String texto = (busca == null) ? "" : busca.trim();

        List<Agendamento> base;
        if(medicoLogado != null) {
            base = agendamentoRepository.findByAgendaMedicoIdAndAgendaDataOrderByAgendaHorario(medicoLogado.getId(), data);
        } else {
            base = agendamentoRepository.findByAgendaDataOrderByAgendaHorario(data);
            if(medico != null)
                base = base.stream().filter(a -> a.getAgenda().getMedico().getId().equals(medico)).toList();
            model.addAttribute("medicos", medicoRepository.findAll());
        }
        if(!texto.isEmpty())
            base = base.stream().filter(a -> a.getPaciente().getNome().toLowerCase().contains(texto.toLowerCase())).toList();

        // Cartões de resumo (contam a lista base, sem o filtro de situação)
        int proximas = 0, atrasados = 0, naoConfirmados = 0, chegaram = 0, emConsulta = 0, atendidas = 0, faltaram = 0, cancelados = 0;
        for(Agendamento a : base) {
            switch(a.getSituacao()) {
                case AGENDADO -> {
                    if(a.isAtrasado()) atrasados++; else proximas++; // Passou mais de 30 min do horário: vai para Atrasados
                    if(!a.isConfirmado()) naoConfirmados++;
                }
                case REALIZADO -> {
                    Consulta c = a.getConsulta();
                    if(c != null && c.isAtendida()) atendidas++;
                    else {
                        proximas++; // Quem chegou ou está em consulta ainda faz parte do que falta no dia
                        if(c != null && c.isEmConsulta()) emConsulta++; else chegaram++;
                    }
                }
                case CANCELADO -> cancelados++;
                case FALTOU -> faltaram++;
            }
        }

        // "Próximo": o primeiro ainda AGENDADO que não começou (só quando o dia é hoje)
        Long proximoId = null;
        if(data.equals(hoje))
            for(Agendamento a : base)
                if(a.getSituacao() == Agendamento.Situacao.AGENDADO && !a.isAtrasado()) {
                    proximoId = a.getId();
                    break;
                }

        List<Agendamento> lista = new ArrayList<>(base.stream().filter(a -> switch(filtro) {
            case "proximas" -> (a.getSituacao() == Agendamento.Situacao.AGENDADO && !a.isAtrasado())
                    || (a.getSituacao() == Agendamento.Situacao.REALIZADO && !(a.getConsulta() != null && a.getConsulta().isAtendida()));
            case "atrasados" -> a.isAtrasado();
            case "naoconfirmado" -> a.getSituacao() == Agendamento.Situacao.AGENDADO && !a.isConfirmado();
            case "chegaram" -> a.getSituacao() == Agendamento.Situacao.REALIZADO && !(a.getConsulta() != null && (a.getConsulta().isAtendida() || a.getConsulta().isEmConsulta()));
            case "emconsulta" -> a.getSituacao() == Agendamento.Situacao.REALIZADO && a.getConsulta() != null && a.getConsulta().isEmConsulta() && !a.getConsulta().isAtendida();
            case "atendidas" -> a.getSituacao() == Agendamento.Situacao.REALIZADO && a.getConsulta() != null && a.getConsulta().isAtendida();
            case "faltou" -> a.getSituacao() == Agendamento.Situacao.FALTOU;
            case "cancelados" -> a.getSituacao() == Agendamento.Situacao.CANCELADO;
            default -> true;
        }).toList());

        Comparator<Agendamento> porHora = Comparator.comparing((Agendamento a) -> a.getAgenda().getHorario());
        Comparator<Agendamento> comparador = switch(col) {
            case "medico" -> Comparator.comparing((Agendamento a) -> a.getAgenda().getMedico().getNome(), String.CASE_INSENSITIVE_ORDER).thenComparing(porHora);
            case "paciente" -> Comparator.comparing((Agendamento a) -> a.getPaciente().getNome(), String.CASE_INSENSITIVE_ORDER).thenComparing(porHora);
            case "situacao" -> Comparator.comparing((Agendamento a) -> a.getSituacao().name()).thenComparing(porHora);
            default -> porHora.thenComparing(a -> a.getAgenda().getMedico().getNome(), String.CASE_INSENSITIVE_ORDER);
        };
        lista.sort(desc ? comparador.reversed() : comparador);

        Paginacao<Agendamento> pagina = new Paginacao<>(lista, page, tam, 25)
                .comFiltros("dia", data.equals(hoje) ? null : data, "situacao", sit, "medico", medico, "busca", texto, "ordem", col, "dir", desc ? "desc" : "asc");
        // Atalho "Quem não confirmou amanhã": quantos agendamentos de amanhã ainda não foram confirmados (o médico, só os seus)
        LocalDate amanha = hoje.plusDays(1);
        List<Agendamento> deAmanha = (medicoLogado != null)
                ? agendamentoRepository.findByAgendaMedicoIdAndAgendaDataOrderByAgendaHorario(medicoLogado.getId(), amanha)
                : agendamentoRepository.findByAgendaDataOrderByAgendaHorario(amanha);
        model.addAttribute("amanha", amanha);
        model.addAttribute("naoConfirmadosAmanha", deAmanha.stream()
                .filter(a -> a.getSituacao() == Agendamento.Situacao.AGENDADO && !a.isConfirmado()).count());

        model.addAttribute("agendamentos", pagina.getItens());
        model.addAttribute("pagina", pagina);
        model.addAttribute("tam", pagina.getTamanho());
        model.addAttribute("data", data);
        model.addAttribute("ehHoje", data.equals(hoje));
        model.addAttribute("diaAnterior", data.minusDays(1));
        model.addAttribute("diaSeguinte", data.plusDays(1));
        model.addAttribute("hoje", hoje);
        model.addAttribute("sit", sit);
        model.addAttribute("col", col);
        model.addAttribute("dirAtual", desc ? "desc" : "asc");
        model.addAttribute("buscaAtual", texto);
        model.addAttribute("medicoAtual", medico);
        model.addAttribute("proximoId", proximoId);
        model.addAttribute("total", base.size());
        model.addAttribute("proximas", proximas);
        model.addAttribute("atrasados", atrasados);
        model.addAttribute("naoConfirmados", naoConfirmados);
        model.addAttribute("chegaram", chegaram);
        model.addAttribute("emConsulta", emConsulta);
        model.addAttribute("atendidas", atendidas);
        model.addAttribute("faltaram", faltaram);
        model.addAttribute("cancelados", cancelados);
        model.addAttribute("filtrado", !padrao.equals(sit) || !texto.isEmpty() || medico != null);
    }
}
