package br.edu.ifto.clinica.controller;

import br.edu.ifto.clinica.model.entity.Agendamento;
import br.edu.ifto.clinica.model.entity.Consulta;
import br.edu.ifto.clinica.model.entity.Medico;
import br.edu.ifto.clinica.model.entity.Paciente;
import br.edu.ifto.clinica.model.repository.AgendamentoRepository;
import br.edu.ifto.clinica.model.repository.ConsultaRepository;
import br.edu.ifto.clinica.model.repository.MedicoRepository;
import br.edu.ifto.clinica.model.repository.PacienteRepository;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Listagem, edição e exclusão das consultas.
 * Desde a Atividade 9 não existe cadastro manual. A consulta é criada quando a chegada do paciente
 * é registrada (método chegada), e na edição só a observação pode ser alterada.
 * A anotação @Controller indica que a classe trata requisições web, e @RequestMapping define
 * o prefixo comum às suas URLs. Com @Transactional, a consulta e a nova situação do agendamento
 * são gravadas juntas. Se algo falhar, nenhuma das duas alterações é gravada (o mesmo vale para a exclusão)
 */
@Transactional
@Controller
@RequestMapping("consultas")
public class ConsultaController {

    private final ConsultaRepository consultaRepository;
    private final MedicoRepository medicoRepository;
    private final PacienteRepository pacienteRepository;
    private final AgendamentoRepository agendamentoRepository;

    /**
     * Como a classe tem apenas um construtor, o Spring o utiliza para entregar os repositórios,
     * sem que seja necessário criá-los com new
     */
    public ConsultaController(ConsultaRepository consultaRepository, MedicoRepository medicoRepository,
                              PacienteRepository pacienteRepository, AgendamentoRepository agendamentoRepository) {
        this.consultaRepository = consultaRepository;
        this.medicoRepository = medicoRepository;
        this.pacienteRepository = pacienteRepository;
        this.agendamentoRepository = agendamentoRepository;
    }

    /**
     * Lista todas as consultas, da mais antiga para a mais recente
     */
    @GetMapping("/list")
    public ModelAndView listar(@RequestParam(defaultValue = "0") int page, ModelMap model) {
        Paginacao<Consulta> pagina = new Paginacao<>(consultaRepository.findTodas(), page);
        model.addAttribute("consultas", pagina.getItens());
        model.addAttribute("pagina", pagina);
        return new ModelAndView("consultas/list", model);
    }

    /**
     * Registra a chegada do paciente, cria a consulta e muda a situação do agendamento para REALIZADO.
     * Só é permitido no dia do horário. O médico registra apenas nos seus horários, e o secretário
     * e o administrador, em qualquer horário. Usa POST, como confirmar e cancelar, porque grava dados
     * (o Spring Security exige o token CSRF)
     */
    @PostMapping("/chegada/{id}")
    public ModelAndView chegada(@PathVariable("id") Long id, @RequestHeader(value = "Referer", required = false) String referer,
                                @AuthenticationPrincipal UserDetails usuarioLogado, RedirectAttributes attributes) {

        // Volta para a página de onde veio o clique: lista de agendamentos ou home
        String destino = Redirecionamento.voltar(referer, "redirect:/");

        Agendamento agendamento = agendamentoRepository.findById(id).orElse(null);
        String erro = null;

        if(agendamento == null) {
            erro = "Agendamento não encontrado";
        } else if(agendamento.getSituacao() != Agendamento.Situacao.AGENDADO) {
            erro = "Só é possível registrar a chegada de agendamentos com a situação AGENDADO";
        } else if(!agendamento.isHoje()) {
            erro = "A chegada só pode ser registrada no dia da consulta";
        } else {
            Medico medicoLogado = medicoRepository.findByLogin(usuarioLogado.getUsername());
            if(medicoLogado != null && !medicoLogado.getId().equals(agendamento.getAgenda().getMedico().getId()))
                erro = "Você só pode registrar a chegada nos seus horários";
        }

        if(erro != null) {
            attributes.addFlashAttribute("erro", erro);
            return new ModelAndView(destino);
        }

        Consulta consulta = new Consulta();
        consulta.setAgendamento(agendamento);
        consulta.setValor(agendamento.getAgenda().getValor()); // O valor vem do horário, que já tinha sido copiado do médico
        agendamento.setSituacao(Agendamento.Situacao.REALIZADO);

        consultaRepository.save(consulta);
        agendamentoRepository.save(agendamento);
        attributes.addFlashAttribute("sucesso", "Chegada de " + agendamento.getPaciente().getNome() + " registrada. A consulta foi criada");
        return new ModelAndView(destino);
    }

    /**
     * Abre a consulta. O médico, o secretário e o administrador podem alterar a observação,
     * e o paciente só vê os dados (o form.html esconde o campo com sec:authorize)
     */
    @GetMapping("/edit/{id}")
    public ModelAndView edit(@PathVariable("id") Long id, @AuthenticationPrincipal UserDetails usuarioLogado, ModelMap model, RedirectAttributes attributes) {
        Consulta consulta = consultaRepository.findById(id).orElse(null);
        String erro = verificaAcesso(consulta, usuarioLogado);

        if(erro != null) {
            attributes.addFlashAttribute("erro", erro);

            // Paciente e médico voltam para a tela de minhas consultas
            if(pacienteRepository.findByLogin(usuarioLogado.getUsername()) != null || medicoRepository.findByLogin(usuarioLogado.getUsername()) != null)
                return new ModelAndView("redirect:/consultas/minhas");

            return new ModelAndView("redirect:/consultas/list");
        }

        model.addAttribute("consulta", consulta);
        return new ModelAndView("consultas/form", model);
    }

    /**
     * Grava apenas a observação. A consulta completa é buscada no banco, de modo que o valor e
     * o agendamento não mudam, mesmo que o formulário seja alterado pelo F12.
     * O médico só altera as suas consultas (verificaAcesso), e o paciente não chega aqui (SecurityConfiguration)
     */
    @PostMapping("/update")
    public ModelAndView update(Consulta dados, @RequestHeader(value = "Referer", required = false) String referer,
                               @AuthenticationPrincipal UserDetails usuarioLogado, RedirectAttributes attributes) {
        // Sem id (formulário alterado pelo F12, por exemplo), o findById daria erro 500. Com null, o verificaAcesso mostra a mensagem
        Consulta consulta;

        if(dados.getId() == null)
            consulta = null;
        else
            consulta = consultaRepository.findById(dados.getId()).orElse(null);

        String erro = verificaAcesso(consulta, usuarioLogado);

        if(erro != null) {
            attributes.addFlashAttribute("erro", erro);

            // Paciente e médico voltam para a tela de minhas consultas
            if(pacienteRepository.findByLogin(usuarioLogado.getUsername()) != null || medicoRepository.findByLogin(usuarioLogado.getUsername()) != null)
                return new ModelAndView("redirect:/consultas/minhas");

            return new ModelAndView("redirect:/consultas/list");
        }

        if(dados.getObservacao() != null && dados.getObservacao().length() > 255) {
            attributes.addFlashAttribute("erro", "A observação deve ter no máximo 255 caracteres");
            return new ModelAndView("redirect:/consultas/edit/" + consulta.getId());
        }

        consulta.setObservacao(dados.getObservacao());
        consultaRepository.save(consulta);
        attributes.addFlashAttribute("sucesso", "Consulta do(a) Paciente '" + consulta.getPaciente().getNome() + "' atualizada com sucesso");

        // Observação rápida feita na página inicial: volta para ela, com os mesmos filtros
        String volta = Redirecionamento.voltar(referer, null);
        if(volta != null)
            return new ModelAndView(volta);

        // Paciente e médico voltam para a tela de minhas consultas
        if(pacienteRepository.findByLogin(usuarioLogado.getUsername()) != null || medicoRepository.findByLogin(usuarioLogado.getUsername()) != null)
            return new ModelAndView("redirect:/consultas/minhas");

        return new ModelAndView("redirect:/consultas/list");
    }

    /**
     * Exclui a consulta e volta o agendamento para AGENDADO, como se a chegada não tivesse sido
     * registrada. O horário continua ocupado. Apenas o administrador tem acesso (SecurityConfiguration)
     */
    @PostMapping("/remove/{id}") // POST é mais seguro que GET para alterar dados
    public ModelAndView remove(@PathVariable("id") Long id, RedirectAttributes attributes) {
        Consulta consulta = consultaRepository.findById(id).orElse(null);

        if(consulta == null) {
            attributes.addFlashAttribute("erro", "Erro ao remover consulta com id = " + id);
            return new ModelAndView("redirect:/consultas/list");
        }

        Agendamento agendamento = consulta.getAgendamento();
        agendamento.setSituacao(Agendamento.Situacao.AGENDADO);
        agendamento.setConsulta(null);

        agendamentoRepository.save(agendamento);
        consultaRepository.delete(consulta);
        attributes.addFlashAttribute("sucesso", "Consulta com id = " + id + " removida com sucesso. O agendamento voltou para AGENDADO");
        return new ModelAndView("redirect:/consultas/list");
    }

    /**
     * Exibe os dados de um paciente e todas as suas consultas, atendendo ao requisito de visualizar as consultas
     * de um paciente. O médico também abre esta página, para ver o que o paciente já fez (inclusive com outros médicos),
     * mas só dos seus pacientes, ou seja, de quem tem pelo menos um agendamento nos seus horários
     */
    @GetMapping("/paciente/{id}")
    public ModelAndView consultaPaciente(@PathVariable("id") Long id, @AuthenticationPrincipal UserDetails usuarioLogado, ModelMap model, RedirectAttributes attributes) {
        Paciente paciente = pacienteRepository.findById(id).orElse(null);
        Medico medico = medicoRepository.findByLogin(usuarioLogado.getUsername()); // null quando não é um médico

        if(paciente == null) { // ID que não existe
            attributes.addFlashAttribute("erro", "Paciente não encontrado");

            if(medico != null)
                return new ModelAndView("redirect:/consultas/minhas"); // O médico volta para a tela de minhas consultas

            return new ModelAndView("redirect:/consultas/list");
        }

        if(medico != null && !agendamentoRepository.existsByPacienteIdAndAgendaMedicoId(id, medico.getId())) {
            attributes.addFlashAttribute("erro", "Você só pode ver os dados dos seus pacientes");
            return new ModelAndView("redirect:/consultas/minhas");
        }

        model.addAttribute("consultas", pacienteRepository.findConsultasById(id));
        model.addAttribute("agendamentos", agendamentoRepository.findByPacienteIdOrderByAgendaDataAscAgendaHorarioAsc(id)); // Todos os agendamentos
        model.addAttribute("paciente", paciente); // Para a view mostrar os dados do paciente
        return new ModelAndView("consultas/detalhes", model);
    }

    /**
     * Exibe todas as consultas realizadas por um médico, atendendo ao requisito de visualizar as consultas
     * de um médico. O médico é extraído do Optional retornado pelo repositório e enviado à view,
     * para que os seus dados apareçam no cabeçalho da página
     */
    @GetMapping("/medico/{id}")
    public ModelAndView consultaMedico(@PathVariable("id") Long id, ModelMap model, RedirectAttributes attributes) {
        Medico medico = medicoRepository.findById(id).orElse(null);

        if(medico == null) { // ID que não existe
            attributes.addFlashAttribute("erro", "Médico não encontrado");
            return new ModelAndView("redirect:/consultas/list");
        }

        model.addAttribute("consultas", medicoRepository.findConsultasById(id));
        model.addAttribute("medico", medico); // Para a view mostrar os dados do médico
        return new ModelAndView("consultas/detalhes", model);
    }

    /**
     * Exibe as consultas do paciente ou do médico que está logado. O usuário logado é entregue
     * pelo Spring Security (@AuthenticationPrincipal)
     */
    @GetMapping("/minhas")
    public ModelAndView minhasConsultas(@AuthenticationPrincipal UserDetails usuarioLogado, ModelMap model, RedirectAttributes attributes) {
        Paciente paciente = pacienteRepository.findByLogin(usuarioLogado.getUsername());

        if (paciente != null) {
            return consultaPaciente(paciente.getId(), usuarioLogado, model, attributes);
        }

        Medico medico = medicoRepository.findByLogin(usuarioLogado.getUsername());
        if (medico == null) {
            throw new IllegalArgumentException("Nenhuma pessoa vinculada a este usuário");
        }

        return consultaMedico(medico.getId(), model, attributes);
    }

    /**
     * Confere se o usuário logado pode abrir a consulta: o paciente e o médico só as suas,
     * o secretário e o administrador, todas. Retorna a mensagem de erro, ou null quando o acesso é permitido
     */
    private String verificaAcesso(Consulta consulta, UserDetails usuarioLogado) {
        if(consulta == null)
            return "Consulta não encontrada";

        Paciente paciente = pacienteRepository.findByLogin(usuarioLogado.getUsername());
        if(paciente != null && !paciente.getId().equals(consulta.getPaciente().getId()))
            return "Você só pode ver as suas consultas";

        Medico medico = medicoRepository.findByLogin(usuarioLogado.getUsername());
        if(medico != null && !medico.getId().equals(consulta.getMedico().getId()))
            return "Você só pode ver as consultas dos seus horários";

        return null;
    }
}
