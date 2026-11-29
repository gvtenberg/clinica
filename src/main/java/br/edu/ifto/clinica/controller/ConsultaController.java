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
 * Controller das consultas.
 * A partir da Atividade 9 não existe cadastro manual: a consulta é criada ao registrar a chegada
 * do paciente (método chegada). Na edição, só a observação pode ser alterada.
 * Somente o administrador exclui, e o agendamento volta para AGENDADO
 *
 * @Controller indica ao Spring que esta classe trata requisições web e devolve nomes de views
 * @RequestMapping define o prefixo comum a todas as URLs mapeadas nesta classe
 * @Transactional: criar a consulta e mudar o agendamento para REALIZADO são gravados juntos;
 * se algo falhar, nenhum dos dois é gravado (o mesmo vale para a exclusão)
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
     * Como a classe possui apenas um construtor, o Spring o utiliza para entregar os
     * repositórios, sem que seja necessário criá-los manualmente com new
     */
    public ConsultaController(ConsultaRepository consultaRepository, MedicoRepository medicoRepository,
                              PacienteRepository pacienteRepository, AgendamentoRepository agendamentoRepository) {
        this.consultaRepository = consultaRepository;
        this.medicoRepository = medicoRepository;
        this.pacienteRepository = pacienteRepository;
        this.agendamentoRepository = agendamentoRepository;
    }

    /**
     * @param model objeto utilizado para transportar dados do controller para a view
     * @return view com a listagem de todas as consultas, da mais antiga para a mais nova
     */
    @GetMapping("/list")
    public ModelAndView listar(ModelMap model) {
        model.addAttribute("consultas", consultaRepository.findTodas());
        return new ModelAndView("consultas/list", model);
    }

    /**
     * Registra a chegada do paciente: cria a consulta e muda o agendamento para REALIZADO.
     * Só no dia do horário; o médico só nos seus horários; o secretário e o administrador em qualquer horário.
     * Por POST, como confirmar e cancelar, porque grava dados (o Spring Security exige o token CSRF)
     * @param id identificador do agendamento
     */
    @PostMapping("/chegada/{id}")
    public ModelAndView chegada(@PathVariable("id") Long id, @AuthenticationPrincipal UserDetails usuarioLogado, RedirectAttributes attributes) {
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
            return new ModelAndView("redirect:/agendamentos/list");
        }

        Consulta consulta = new Consulta();
        consulta.setAgendamento(agendamento);
        consulta.setValor(agendamento.getAgenda().getValor()); // O valor vem do horário (que já foi copiado do médico)
        agendamento.setSituacao(Agendamento.Situacao.REALIZADO);

        consultaRepository.save(consulta);
        agendamentoRepository.save(agendamento);
        attributes.addFlashAttribute("sucesso", "Chegada de " + agendamento.getPaciente().getNome() + " registrada. A consulta foi criada");
        return new ModelAndView("redirect:/agendamentos/list");
    }

    /**
     * @param id identificador da consulta a ser editada
     * @return formulário que mostra os dados da consulta e deixa alterar só a observação
     */
    @GetMapping("/edit/{id}")
    public ModelAndView edit(@PathVariable("id") Long id, ModelMap model, RedirectAttributes attributes) {
        Consulta consulta = consultaRepository.findById(id).orElse(null);

        if(consulta == null) {
            attributes.addFlashAttribute("erro", "Consulta não encontrada");
            return new ModelAndView("redirect:/consultas/list");
        }

        model.addAttribute("consulta", consulta);
        return new ModelAndView("consultas/form", model);
    }

    /**
     * Grava só a observação. O formulário envia o id e a observação; a consulta completa é buscada
     * no banco, então valor e agendamento não mudam, mesmo que alguém altere o formulário pelo F12
     */
    @PostMapping("/update")
    public ModelAndView update(Consulta dados, RedirectAttributes attributes) {
        Consulta consulta = consultaRepository.findById(dados.getId()).orElse(null);

        if(consulta == null) {
            attributes.addFlashAttribute("erro", "Consulta não encontrada");
            return new ModelAndView("redirect:/consultas/list");
        }

        consulta.setObservacao(dados.getObservacao());
        consultaRepository.save(consulta);
        attributes.addFlashAttribute("sucesso", "Consulta do(a) Paciente '" + consulta.getPaciente().getNome() + "' atualizada com sucesso");
        return new ModelAndView("redirect:/consultas/list");
    }

    /**
     * Exclui a consulta (somente o administrador, pela SecurityConfiguration) e volta o agendamento
     * para AGENDADO, como se a chegada não tivesse sido registrada. O horário continua ocupado
     * @param id identificador da consulta a ser excluída
     */
    @GetMapping("/remove/{id}") // Por que não usar DeleteMapping?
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
     * @param id identificador do paciente
     * @param model objeto utilizado para transportar dados do controller para a view
     * @return view com todas as consultas do paciente informado.
     * Atende ao requisito de visualizar todas as consultas de um paciente. A entidade Paciente é extraída
     * do Optional retornado pelo repositório para ser exibida nos detalhes do cabeçalho da view.
     */
    @GetMapping("/paciente/{id}")
    public ModelAndView consultaPaciente(@PathVariable("id") Long id, ModelMap model) {
        model.addAttribute("consultas", pacienteRepository.findConsultasById(id));
        model.addAttribute("paciente", pacienteRepository.findById(id).orElseThrow()); // Para a view mostrar mais dados
        return new ModelAndView("consultas/detalhes", model);
    }

    /**
     * @param id identificador do médico
     * @param model objeto utilizado para transportar dados do controller para a view
     * @return view com todas as consultas realizadas pelo médico informado.
     * Atende ao requisito de visualizar todas as consultas realizadas por um médico. A entidade Medico é extraída
     * do Optional retornado pelo repositório para ser exibida nos detalhes do cabeçalho da view.
     */
    @GetMapping("/medico/{id}")
    public ModelAndView consultaMedico(@PathVariable("id") Long id, ModelMap model) {
        model.addAttribute("consultas", medicoRepository.findConsultasById(id));
        model.addAttribute("medico", medicoRepository.findById(id).orElseThrow()); // Para a view mostrar mais dados
        return new ModelAndView("consultas/detalhes", model);
    }

    /**
     * @param usuarioLogado usuário autenticado, entregue pelo Spring Security
     * @param model objeto utilizado para transportar dados do controller para a view
     * @return view com as consultas do paciente ou do médico que está logado
     */
    @GetMapping("/minhas")
    public ModelAndView minhasConsultas(@AuthenticationPrincipal UserDetails usuarioLogado, ModelMap model) {
        Paciente paciente = pacienteRepository.findByLogin(usuarioLogado.getUsername());
        if (paciente != null) {
            return consultaPaciente(paciente.getId(), model);
        }

        Medico medico = medicoRepository.findByLogin(usuarioLogado.getUsername());
        if (medico == null) {
            throw new IllegalArgumentException("Nenhuma pessoa vinculada a este usuário");
        }

        return consultaMedico(medico.getId(), model);
    }
}
