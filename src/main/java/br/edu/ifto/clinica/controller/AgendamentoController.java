package br.edu.ifto.clinica.controller;

import br.edu.ifto.clinica.model.entity.*;
import br.edu.ifto.clinica.model.repository.AgendaRepository;
import br.edu.ifto.clinica.model.repository.AgendamentoRepository;
import br.edu.ifto.clinica.model.repository.ConsultaRepository;
import br.edu.ifto.clinica.model.repository.MedicoRepository;
import br.edu.ifto.clinica.model.repository.PacienteRepository;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Agendamento, confirmação de presença e cancelamento.
 * O paciente agenda para si mesmo, e o secretário e o administrador escolhem o paciente.
 * O paciente só confirma ou cancela os seus agendamentos, com pelo menos 24 horas de antecedência.
 * O secretário e o administrador podem fazer isso a qualquer momento.
 * Com @Transactional, o agendamento e a mudança de situação do horário são gravados juntos.
 * Se algo falhar, nenhuma das duas alterações é gravada
 */
@Transactional
@Controller
@RequestMapping("agendamentos")
public class AgendamentoController {

    private final AgendamentoRepository agendamentoRepository;
    private final AgendaRepository agendaRepository;
    private final PacienteRepository pacienteRepository;
    private final MedicoRepository medicoRepository;

    private final ConsultaRepository consultaRepository;

    public AgendamentoController(AgendamentoRepository agendamentoRepository, AgendaRepository agendaRepository,
                                 PacienteRepository pacienteRepository, MedicoRepository medicoRepository, ConsultaRepository consultaRepository) {
        this.consultaRepository = consultaRepository;
        this.agendamentoRepository = agendamentoRepository;
        this.agendaRepository = agendaRepository;
        this.pacienteRepository = pacienteRepository;
        this.medicoRepository = medicoRepository;
    }

    /**
     * Abre a tela de agendamento do horário escolhido na lista de horários livres.
     * Para o paciente, a tela já vem com o seu nome. Para o secretário e o administrador, vem a lista de pacientes
     */
    @GetMapping("/form/{idAgenda}")
    public ModelAndView form(@PathVariable("idAgenda") Long idAgenda, @RequestParam(required = false) Long remarcar,
                             @RequestParam(required = false) Long retorno, @RequestParam(required = false) Long paciente,
                             @AuthenticationPrincipal UserDetails usuarioLogado, ModelMap model, RedirectAttributes attributes) {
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

        // Remarcação: o paciente já vem escolhido (o do agendamento antigo) e o formulário leva o id do antigo
        if(remarcar != null) {
            Agendamento antigo = agendamentoRepository.findById(remarcar).orElse(null);
            if(verificaPermissao(antigo, usuarioLogado) == null) {
                agendamento.setPaciente(antigo.getPaciente());
                model.addAttribute("remarcar", remarcar);
                model.addAttribute("antigo", antigo);
            }
        }

        // Retorno: o paciente já vem escolhido (o da consulta) e o formulário leva o id da consulta
        if(retorno != null) {
            Consulta original = consultaRepository.findById(retorno).orElse(null);
            if(original != null && original.isRetornoDisponivel()) {
                agendamento.setPaciente(original.getPaciente());
                model.addAttribute("retorno", retorno);
                model.addAttribute("original", original);
            }
        }

        // Paciente recém-cadastrado pelo cadastro rápido (só a equipe escolhe o paciente): já vem selecionado
        if(paciente != null && pacienteLogado == null && agendamento.getPaciente() == null)
            agendamento.setPaciente(pacienteRepository.findById(paciente).orElse(null));

        model.addAttribute("agendamento", agendamento);
        return new ModelAndView("agendamentos/form", model);
    }

    /**
     * Começa a remarcação: leva ao calendário do mesmo médico para escolher o novo horário.
     * O agendamento antigo só é cancelado (motivo "Remarcado") quando o novo for salvo
     */
    @GetMapping("/remarcar/{id}")
    public ModelAndView remarcar(@PathVariable("id") Long id, @AuthenticationPrincipal UserDetails usuarioLogado, RedirectAttributes attributes) {
        Agendamento agendamento = agendamentoRepository.findById(id).orElse(null);
        String erro = verificaPermissao(agendamento, usuarioLogado);

        if(erro != null) {
            attributes.addFlashAttribute("erro", erro);
            return new ModelAndView("redirect:/agendamentos/list");
        }

        return new ModelAndView("redirect:/agenda/list?medico=" + agendamento.getAgenda().getMedico().getId() + "&remarcar=" + id);
    }

    /**
     * Salva o agendamento e muda a situação do horário para AGENDADO.
     * Quando o usuário logado é paciente, o agendamento é sempre dele, mesmo que outro paciente
     * seja enviado no formulário
     */
    @PostMapping("/save")
    public ModelAndView save(Agendamento agendamento, BindingResult result, @RequestParam(required = false) Long remarcar,
                             @RequestParam(required = false) Long retorno,
                             @AuthenticationPrincipal UserDetails usuarioLogado, ModelMap model, RedirectAttributes attributes) {
        Agenda agenda = null;
        if(agendamento.getAgenda() != null && agendamento.getAgenda().getId() != null) // O formulário envia só o id do horário, então o horário completo é buscado no banco
            agenda = agendaRepository.findById(agendamento.getAgenda().getId()).orElse(null);

        if(agenda == null){
            attributes.addFlashAttribute("erro", "Horário não encontrado");
            return new ModelAndView("redirect:/agenda/list");
        }
        // Campos que o formulário não envia são ignorados, para que um id enviado pelo F12 não sobrescreva o agendamento de outra pessoa
        agendamento.setId(null);
        agendamento.setConsulta(null);
        agendamento.setMotivoCancelamento(null);
        agendamento.setAgenda(agenda);

        Paciente pacienteLogado = pacienteRepository.findByLogin(usuarioLogado.getUsername());
        Paciente paciente;

        if(pacienteLogado != null) {
            paciente = pacienteLogado; // O servidor ignora o paciente enviado pelo formulário e usa o paciente logado
        } else if(agendamento.getPaciente() == null || agendamento.getPaciente().getId() == null) {
            paciente = null; // O secretário ou o administrador não escolheu o paciente no formulário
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

        // Retorno: a consulta original precisa ser do mesmo paciente e do mesmo médico, estar no prazo de 30 dias e não ter retorno marcado
        if(retorno != null) {
            Consulta original = consultaRepository.findById(retorno).orElse(null);
            if(original == null || !original.isRetornoDisponivel() || !original.getPaciente().getId().equals(paciente.getId())
                    || !original.getMedico().getId().equals(agenda.getMedico().getId())) {
                attributes.addFlashAttribute("erro", "Não é possível marcar este retorno: confira o prazo de 30 dias, o médico e se já há retorno marcado");
                return new ModelAndView("redirect:/agendamentos/list");
            }
            agendamento.setRetornoDe(original);
        }

        // Remarcação: o agendamento antigo (do mesmo paciente) é cancelado e o seu horário volta a ficar livre
        boolean remarcado = false;
        if(remarcar != null) {
            Agendamento antigo = agendamentoRepository.findById(remarcar).orElse(null);
            if(verificaPermissao(antigo, usuarioLogado) == null && antigo.getPaciente().getId().equals(paciente.getId())) {
                antigo.setSituacao(Agendamento.Situacao.CANCELADO);
                antigo.setMotivoCancelamento("Remarcado");
                antigo.getAgenda().setSituacao(Agenda.Situacao.DISPONIVEL);
                agendaRepository.save(antigo.getAgenda());
                agendamentoRepository.save(antigo);
                remarcado = true;
            }
        }

        agendamento.setSituacao(Agendamento.Situacao.AGENDADO);
        agendamento.setConfirmado(false);
        agenda.setSituacao(Agenda.Situacao.AGENDADO); // O horário sai da lista de livres

        agendaRepository.save(agenda);
        agendamentoRepository.save(agendamento);
        attributes.addFlashAttribute("sucesso", (remarcado ? "Agendamento de " + paciente.getNome() + " remarcado com sucesso." : "Agendamento de " + paciente.getNome() + " realizado com sucesso."));
        attributes.addFlashAttribute("acaoUrl", "/agendamentos/list");
        attributes.addFlashAttribute("acaoTexto", "Ver agendamentos");
        return new ModelAndView("redirect:/agendamentos/list");
    }

    /**
     * "Chamar mais cedo": passa um paciente AGENDADO de hoje para o primeiro horário livre do mesmo médico que ainda não passou
     * (por exemplo, o de quem faltou ou cancelou). O horário antigo volta a ficar livre
     */
    @PostMapping("/antecipar/{id}")
    @Transactional
    public ModelAndView antecipar(@PathVariable("id") Long id, @RequestHeader(value = "Referer", required = false) String referer,
                                  RedirectAttributes attributes) {
        Agendamento ag = agendamentoRepository.findById(id).orElse(null);
        String destino = Redirecionamento.voltar(referer, "redirect:/");
        if(ag == null || ag.getSituacao() != Agendamento.Situacao.AGENDADO || !ag.getAgenda().getData().equals(LocalDate.now())) {
            attributes.addFlashAttribute("erro", "Só é possível chamar mais cedo um paciente agendado para hoje");
            return new ModelAndView(destino);
        }

        Agenda atual = ag.getAgenda();
        Agenda livre = agendaRepository.findLivresDoPeriodo(Agenda.Situacao.DISPONIVEL, atual.getMedico().getId(), null,
                        LocalDate.now(), LocalDate.now(), LocalDate.now(), java.time.LocalTime.now()).stream()
                .filter(a -> a.getHorario().isBefore(atual.getHorario()))
                .findFirst().orElse(null);
        if(livre == null) {
            attributes.addFlashAttribute("erro", "Dr.(a) " + atual.getMedico().getNome() + " não tem horário livre mais cedo hoje");
            return new ModelAndView(destino);
        }

        livre.setSituacao(Agenda.Situacao.AGENDADO);
        atual.setSituacao(Agenda.Situacao.DISPONIVEL);
        ag.setAgenda(livre);
        agendaRepository.save(livre);
        agendaRepository.save(atual);
        agendamentoRepository.save(ag);
        attributes.addFlashAttribute("sucesso", ag.getPaciente().getNome() + " foi passado(a) das " + atual.getHorario() + " para as " + livre.getHorario());
        return new ModelAndView(destino);
    }

    /**
     * Lista os agendamentos. O paciente vê os seus, o médico vê os dos seus horários,
     * e o secretário e o administrador veem todos
     */
    @GetMapping("/list")
    public ModelAndView listar(@RequestParam(required = false) String periodo, @RequestParam(required = false) String situacao,
                               @RequestParam(required = false) Long medico, @RequestParam(required = false) String busca,
                               @RequestParam(defaultValue = "0") int page, @RequestParam(required = false) Integer tam,
                               @AuthenticationPrincipal UserDetails usuarioLogado, ModelMap model) {
        Paciente pacienteLogado = pacienteRepository.findByLogin(usuarioLogado.getUsername());
        Medico medicoLogado = medicoRepository.findByLogin(usuarioLogado.getUsername());
        List<Agendamento> todos;

        if(pacienteLogado != null) {
            todos = agendamentoRepository.findDoPaciente(pacienteLogado.getId());
        } else if(medicoLogado != null) {
            todos = agendamentoRepository.findDoMedico(medicoLogado.getId());
        } else {
            todos = agendamentoRepository.findTodos();
        }

        // Filtros (o servidor confere cada valor): período, situação, médico (só equipe) e nome do paciente (só equipe)
        String per = periodo != null && List.of("proximos", "passados", "todos").contains(periodo) ? periodo : "proximos";
        String sit = situacao != null && List.of("AGENDADO", "REALIZADO", "CANCELADO", "FALTOU").contains(situacao) ? situacao : "";
        String texto = busca == null ? "" : busca.trim();
        LocalDate hoje = LocalDate.now();

        List<Agendamento> lista = new ArrayList<>(todos.stream()
                .filter(a -> per.equals("todos") || (per.equals("proximos") ? !a.getAgenda().getData().isBefore(hoje) : a.getAgenda().getData().isBefore(hoje)))
                .filter(a -> sit.isEmpty() || a.getSituacao().name().equals(sit))
                .filter(a -> medico == null || medicoLogado != null || a.getAgenda().getMedico().getId().equals(medico))
                .filter(a -> texto.isEmpty() || pacienteLogado != null || a.getPaciente().getNome().toLowerCase().contains(texto.toLowerCase()))
                .toList());

        // Próximos: do mais perto para o mais longe. Passados e todos: do mais recente para o mais antigo
        Comparator<Agendamento> porData = Comparator.comparing((Agendamento a) -> a.getAgenda().getData())
                .thenComparing(a -> a.getAgenda().getHorario());
        lista.sort(per.equals("proximos") ? porData : porData.reversed());

        Paginacao<Agendamento> pagina = new Paginacao<>(lista, page, tam, 10)
                .comFiltros("periodo", per, "situacao", sit, "medico", medicoLogado == null ? medico : null, "busca", texto);
        model.addAttribute("agendamentos", pagina.getItens());
        model.addAttribute("pagina", pagina);
        model.addAttribute("tam", pagina.getTamanho());
        model.addAttribute("periodo", per);
        model.addAttribute("situacaoAtual", sit);
        model.addAttribute("medicoAtual", medico);
        model.addAttribute("buscaAtual", texto);
        model.addAttribute("filtrado", !sit.isEmpty() || !texto.isEmpty() || medico != null);
        if(pacienteLogado == null && medicoLogado == null)
            model.addAttribute("medicos", medicoRepository.findAllByOrderByNome());

        return new ModelAndView("agendamentos/list", model);
    }

    /**
     * Registra que o paciente confirmou que irá à consulta ("eu vou"). Usa POST, como o cancelamento
     */
    @PostMapping("/confirmar/{id}")
    public ModelAndView confirmar(@PathVariable("id") Long id, @RequestHeader(value = "Referer", required = false) String referer,
                                  @AuthenticationPrincipal UserDetails usuarioLogado, RedirectAttributes attributes) {
        Agendamento agendamento = agendamentoRepository.findById(id).orElse(null);
        String erro = verificaPermissao(agendamento, usuarioLogado);

        if(erro != null) {
            attributes.addFlashAttribute("erro", erro);
        } else {
            agendamento.setConfirmado(true);
            agendamentoRepository.save(agendamento);
            attributes.addFlashAttribute("sucesso", "Presença confirmada");
        }

        return new ModelAndView(Redirecionamento.voltar(referer, "redirect:/agendamentos/list"));
    }

    /**
     * Confirma vários agendamentos de uma vez (caixas marcadas na página inicial do secretário).
     * Cada um passa pela mesma verificação de permissão do confirmar, e os que não puderem são contados à parte
     */
    @PostMapping("/confirmar-lote")
    public ModelAndView confirmarLote(@RequestParam(value = "ids", required = false) List<Long> ids,
                                      @RequestHeader(value = "Referer", required = false) String referer,
                                      @AuthenticationPrincipal UserDetails usuarioLogado, RedirectAttributes attributes) {
        int confirmados = 0;
        if(ids != null) {
            for(Long id : ids) {
                Agendamento agendamento = agendamentoRepository.findById(id).orElse(null);
                if(verificaPermissao(agendamento, usuarioLogado) == null) {
                    agendamento.setConfirmado(true);
                    agendamentoRepository.save(agendamento);
                    confirmados++;
                }
            }
        }

        if(confirmados == 0)
            attributes.addFlashAttribute("erro", "Marque pelo menos um agendamento para confirmar");
        else
            attributes.addFlashAttribute("sucesso", confirmados + " presença(s) confirmada(s)");

        return new ModelAndView(Redirecionamento.voltar(referer, "redirect:/"));
    }

    /**
     * Abre a tela em que se informa o motivo do cancelamento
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
     * Cancela o agendamento e devolve o horário para a lista de horários livres.
     * O formulário envia apenas o id e o motivo, e o agendamento completo é buscado no banco
     */
    @PostMapping("/cancelar")
    public ModelAndView cancelar(Agendamento dados, @AuthenticationPrincipal UserDetails usuarioLogado, RedirectAttributes attributes) {
        // Sem id (formulário alterado pelo F12, pore exemplo), o findById daria erro 500. Com null, o verificaPermissao mostra a mensagem
        Agendamento agendamento = dados.getId() == null ? null : agendamentoRepository.findById(dados.getId()).orElse(null);
        String erro = verificaPermissao(agendamento, usuarioLogado);

        if(erro != null) {
            attributes.addFlashAttribute("erro", erro);
            return new ModelAndView("redirect:/agendamentos/list");
        }

        if(dados.getMotivoCancelamento() == null || dados.getMotivoCancelamento().isBlank()) {
            attributes.addFlashAttribute("erro", "Informe o motivo do cancelamento");
            return new ModelAndView("redirect:/agendamentos/cancelar/" + agendamento.getId());
        }

        if(dados.getMotivoCancelamento().trim().length() > 255) {
            attributes.addFlashAttribute("erro", "O motivo deve ter no máximo 255 caracteres");
            return new ModelAndView("redirect:/agendamentos/cancelar/" + agendamento.getId());
        }

        agendamento.setSituacao(Agendamento.Situacao.CANCELADO);
        agendamento.setMotivoCancelamento(dados.getMotivoCancelamento().trim());
        agendamento.getAgenda().setSituacao(Agenda.Situacao.DISPONIVEL); // O horário volta a ficar livre

        agendaRepository.save(agendamento.getAgenda());
        agendamentoRepository.save(agendamento);
        attributes.addFlashAttribute("sucesso", "Agendamento cancelado. O horário voltou a ficar livre.");
        attributes.addFlashAttribute("acaoPostUrl", "/agendamentos/desfazer/" + agendamento.getId());
        attributes.addFlashAttribute("acaoPostTexto", "Desfazer cancelamento");
        attributes.addFlashAttribute("acaoUrl", "/agenda/list?medico=" + agendamento.getAgenda().getMedico().getId());
        attributes.addFlashAttribute("acaoTexto", "Marcar outro horário com este médico");
        return new ModelAndView("redirect:/agendamentos/list");
    }

    /**
     * Desfaz um cancelamento (botão da mensagem que aparece logo depois de cancelar): volta o agendamento para AGENDADO,
     * se o horário ainda estiver livre e não tiver passado. Vale a mesma regra do cancelamento (paciente só os seus, até 24h antes).
     * Cancelamentos feitos por uma remarcação não podem ser desfeitos
     */
    @PostMapping("/desfazer/{id}")
    public ModelAndView desfazer(@PathVariable("id") Long id, @AuthenticationPrincipal UserDetails usuarioLogado, RedirectAttributes attributes) {
        Agendamento agendamento = agendamentoRepository.findById(id).orElse(null);
        String erro = null;

        if(agendamento == null || agendamento.getSituacao() != Agendamento.Situacao.CANCELADO || "Remarcado".equals(agendamento.getMotivoCancelamento()))
            erro = "Este cancelamento não pode ser desfeito";
        else if(agendamento.getAgenda().getSituacao() != Agenda.Situacao.DISPONIVEL || agendamento.isJaComecou())
            erro = "O horário já foi ocupado por outro agendamento ou já passou";
        else if(pacienteRepository.findByLogin(usuarioLogado.getUsername()) != null) {
            Paciente logado = pacienteRepository.findByLogin(usuarioLogado.getUsername());
            if(!logado.getId().equals(agendamento.getPaciente().getId()) || !agendamento.faltamMaisDe24h())
                erro = "Você só pode desfazer os seus cancelamentos, até 24 horas antes";
        } else if(medicoRepository.findByLogin(usuarioLogado.getUsername()) != null)
            erro = "O médico não altera agendamentos";

        if(erro != null) {
            attributes.addFlashAttribute("erro", erro);
            return new ModelAndView("redirect:/agendamentos/list");
        }

        agendamento.setSituacao(Agendamento.Situacao.AGENDADO);
        agendamento.setMotivoCancelamento(null);
        agendamento.getAgenda().setSituacao(Agenda.Situacao.AGENDADO);
        agendaRepository.save(agendamento.getAgenda());
        agendamentoRepository.save(agendamento);
        attributes.addFlashAttribute("sucesso", "Cancelamento desfeito: o agendamento voltou a valer");
        return new ModelAndView("redirect:/agendamentos/list");
    }

    /**
     * Marca que o paciente faltou. Só para agendamentos AGENDADO cujo horário já começou.
     * O médico marca apenas nos seus horários, e o secretário e o administrador, em qualquer um.
     * O horário continua ocupado (não volta a ficar livre), porque já passou
     */
    @PostMapping("/faltou/{id}")
    public ModelAndView faltou(@PathVariable("id") Long id, @RequestHeader(value = "Referer", required = false) String referer,
                               @AuthenticationPrincipal UserDetails usuarioLogado, RedirectAttributes attributes) {

        // Volta para a página de onde veio o clique: lista de agendamentos ou home
        String destino = Redirecionamento.voltar(referer, "redirect:/");

        Agendamento agendamento = agendamentoRepository.findById(id).orElse(null);

        if(agendamento == null || agendamento.getSituacao() != Agendamento.Situacao.AGENDADO) {
            attributes.addFlashAttribute("erro", "Só é possível marcar falta em agendamentos com a situação AGENDADO");
            return new ModelAndView(destino);
        }

        Medico medicoLogado = medicoRepository.findByLogin(usuarioLogado.getUsername());
        if(medicoLogado != null && !medicoLogado.getId().equals(agendamento.getAgenda().getMedico().getId())) {
            attributes.addFlashAttribute("erro", "Você só pode marcar falta nos seus horários");
            return new ModelAndView(destino);
        }

        if(!agendamento.isJaComecou()) {
            attributes.addFlashAttribute("erro", "A falta só pode ser marcada depois do horário da consulta");
            return new ModelAndView(destino);
        }

        agendamento.setSituacao(Agendamento.Situacao.FALTOU);
        agendamentoRepository.save(agendamento);
        attributes.addFlashAttribute("sucesso", "Falta de " + agendamento.getPaciente().getNome() + " registrada");
        return new ModelAndView(destino);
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
     * Regras comuns à confirmação e ao cancelamento.
     * Retorna a mensagem de erro, ou null quando a ação é permitida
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

        return null; // O secretário e o administrador sempre podem confirmar e cancelar
    }

    /**
     * Chamado pelo Spring quando um método deste controller lança ObjectOptimisticLockingFailureException,
     * ou seja, quando outra pessoa alterou o mesmo horário ao mesmo tempo (@Version da Agenda).
     * Nesse momento o @Transactional já desfez tudo, então nada foi gravado para esta pessoa
     */
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ModelAndView alteradoAoMesmoTempo(RedirectAttributes attributes) {
        attributes.addFlashAttribute("erro", "Este horário acabou de ser agendado ou alterado por outra pessoa. Escolha outro horário");
        return new ModelAndView("redirect:/agenda/list");
    }
}
