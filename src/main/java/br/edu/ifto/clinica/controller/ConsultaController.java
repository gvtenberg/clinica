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

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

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
    public ModelAndView listar(@RequestParam(required = false) String periodo, @RequestParam(required = false) Long medico,
                               @RequestParam(required = false) String busca, @RequestParam(defaultValue = "0") int page,
                               @RequestParam(required = false) Integer tam, ModelMap model) {
        // Filtros (o servidor confere cada valor): período, médico e nome do paciente. A lista vem da mais recente para a mais antiga
        String per = periodo != null && List.of("hoje", "7", "30").contains(periodo) ? periodo : "todas";
        String texto = busca == null ? "" : busca.trim();
        LocalDate hoje = LocalDate.now();

        List<Consulta> lista = new ArrayList<>(consultaRepository.findTodas().stream()
                .filter(c -> per.equals("todas") || !c.getData().toLocalDate().isBefore(per.equals("hoje") ? hoje : hoje.minusDays(Long.parseLong(per))))
                .filter(c -> medico == null || c.getMedico().getId().equals(medico))
                .filter(c -> texto.isEmpty() || c.getPaciente().getNome().toLowerCase().contains(texto.toLowerCase()))
                .toList());
        lista.sort(Comparator.comparing(Consulta::getData).reversed());

        Paginacao<Consulta> pagina = new Paginacao<>(lista, page, tam, 10).comFiltros("periodo", per, "medico", medico, "busca", texto);
        model.addAttribute("consultas", pagina.getItens());
        model.addAttribute("pagina", pagina);
        model.addAttribute("tam", pagina.getTamanho());
        model.addAttribute("somaValores", lista.stream().mapToDouble(Consulta::getValor).sum()); // Total de todas as consultas filtradas, não só as da página
        model.addAttribute("periodo", per);
        model.addAttribute("medicoAtual", medico);
        model.addAttribute("buscaAtual", texto);
        model.addAttribute("medicos", medicoRepository.findAllByOrderByNome());
        model.addAttribute("filtrado", !per.equals("todas") || medico != null || !texto.isEmpty());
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
        // O valor vem do horário, que já tinha sido copiado do médico. O retorno não é cobrado
        consulta.setValor(agendamento.getRetornoDe() != null ? 0.0 : agendamento.getAgenda().getValor());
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
     * Chama o paciente que já chegou para a consulta (passa a "Em consulta"). Médico (os seus pacientes), secretário e administrador.
     * Cada médico atende um paciente por vez: se já há outro em consulta, nada muda e a tela mostra um aviso com dois botões, que
     * reenviam este mesmo pedido com anterior=concluir (conclui o atendimento do anterior) ou anterior=voltar (devolve o anterior para a espera)
     */
    @PostMapping("/chamar/{id}")
    public ModelAndView chamar(@PathVariable("id") Long id, @RequestParam(required = false) String anterior,
                               @RequestParam(required = false) String observacao,
                               @RequestHeader(value = "Referer", required = false) String referer,
                               @AuthenticationPrincipal UserDetails usuarioLogado, RedirectAttributes attributes) {
        String destino = Redirecionamento.voltarComConsulta(referer,
                medicoRepository.findByLogin(usuarioLogado.getUsername()) != null ? "redirect:/consultas/minhas" : "redirect:/consultas/list");
        Consulta consulta = consultaRepository.findById(id).orElse(null);
        String erro = pacienteRepository.findByLogin(usuarioLogado.getUsername()) != null ? "O paciente não chama pacientes" : verificaAcesso(consulta, usuarioLogado);

        if(erro == null && (consulta.isAtendida() || consulta.isEmConsulta()))
            erro = "Este paciente já foi chamado ou atendido";

        if(erro != null) {
            attributes.addFlashAttribute("erro", erro);
            return new ModelAndView(destino);
        }

        // Outro paciente do mesmo médico em consulta hoje?
        Consulta atual = null;
        for(Consulta c : consultaRepository.findEmConsulta(consulta.getMedico().getId()))
            if(!c.isAtendida() && c.getData().toLocalDate().equals(LocalDate.now()))
                atual = c;

        if(atual != null) {
            if("concluir".equals(anterior)) {
                atual.setAtendida(true);
                atual.setEmConsulta(false);
            } else if("voltar".equals(anterior)) {
                atual.setEmConsulta(false);
            } else {
                attributes.addFlashAttribute("conflitoNovoId", consulta.getId());
                attributes.addFlashAttribute("conflitoNovo", consulta.getPaciente().getNome());
                attributes.addFlashAttribute("conflitoAtual", atual.getPaciente().getNome());
                attributes.addFlashAttribute("conflitoMedico", consulta.getMedico().getNome());
                return new ModelAndView(destino);
            }
            consultaRepository.save(atual);
        }

        if(observacao != null && observacao.length() <= 255)
            consulta.setObservacao(observacao); // A observação já digitada na linha não se perde ao chamar
        consulta.setEmConsulta(true);
        consultaRepository.save(consulta);
        attributes.addFlashAttribute("sucesso", consulta.getPaciente().getNome() + " foi chamado(a) para a consulta");
        return new ModelAndView(destino);
    }

    /**
     * Conclui o atendimento (também direto de "Chegou", sem passar por "Em consulta"): marca a consulta como atendida (sai de "Chegaram" e vai para "Atendidas" na página inicial)
     * e grava a observação digitada junto. Só o médico da consulta e a equipe; o paciente não chega aqui
     */
    @PostMapping("/atender/{id}")
    public ModelAndView atender(@PathVariable("id") Long id, @RequestParam(required = false) String observacao,
                                @RequestParam(required = false) String confirmar,
                                @RequestHeader(value = "Referer", required = false) String referer,
                                @AuthenticationPrincipal UserDetails usuarioLogado, RedirectAttributes attributes) {
        String destino = Redirecionamento.voltarComConsulta(referer,
                medicoRepository.findByLogin(usuarioLogado.getUsername()) != null ? "redirect:/consultas/minhas" : "redirect:/consultas/list");
        Consulta consulta = consultaRepository.findById(id).orElse(null);
        String erro = pacienteRepository.findByLogin(usuarioLogado.getUsername()) != null ? "O paciente não conclui atendimentos" : verificaAcesso(consulta, usuarioLogado);

        if(erro == null && consulta.isAtendida())
            erro = "O atendimento deste paciente já foi concluído";

        if(erro == null && observacao != null && observacao.length() > 255)
            erro = "A observação deve ter no máximo 255 caracteres";

        if(erro != null) {
            attributes.addFlashAttribute("erro", erro);
            return new ModelAndView(destino);
        }

        // Concluir um paciente que NÃO é o que está em consulta agora: pede confirmação (botão "Concluir mesmo assim")
        if(!consulta.isEmConsulta() && !"sim".equals(confirmar)) {
            for(Consulta c : consultaRepository.findEmConsulta(consulta.getMedico().getId())) {
                if(!c.isAtendida() && c.getData().toLocalDate().equals(LocalDate.now())) {
                    attributes.addFlashAttribute("confirmaAtenderId", consulta.getId());
                    attributes.addFlashAttribute("confirmaAtender", consulta.getPaciente().getNome());
                    attributes.addFlashAttribute("confirmaAtual", c.getPaciente().getNome());
                    attributes.addFlashAttribute("confirmaMedico", consulta.getMedico().getNome());
                    attributes.addFlashAttribute("confirmaObs", observacao);
                    return new ModelAndView(destino);
                }
            }
        }

        if(observacao != null)
            consulta.setObservacao(observacao);
        consulta.setAtendida(true);
        consulta.setEmConsulta(false);
        consultaRepository.save(consulta);
        attributes.addFlashAttribute("sucesso", "Atendimento de " + consulta.getPaciente().getNome() + " concluído");
        return new ModelAndView(destino);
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
    public ModelAndView consultaPaciente(@PathVariable("id") Long id, @RequestParam(defaultValue = "0") int page, @RequestParam(required = false) Integer tam,
                                         @AuthenticationPrincipal UserDetails usuarioLogado, ModelMap model, RedirectAttributes attributes) {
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
        List<Agendamento> todosAgendamentos = new ArrayList<>(agendamentoRepository.findByPacienteIdOrderByAgendaDataAscAgendaHorarioAsc(id));
        Collections.reverse(todosAgendamentos); // Do mais recente para o mais antigo
        Paginacao<Agendamento> pagina = new Paginacao<>(todosAgendamentos, page, tam, 10).comFiltros();
        model.addAttribute("agendamentos", todosAgendamentos); // Todos os agendamentos (para os totais)
        model.addAttribute("agendamentosPagina", pagina.getItens()); // Só os da página, para as linhas da tabela
        model.addAttribute("pagina", pagina);
        model.addAttribute("paciente", paciente); // Para a view mostrar os dados do paciente
        return new ModelAndView("consultas/detalhes", model);
    }

    /**
     * Exibe todas as consultas realizadas por um médico, atendendo ao requisito de visualizar as consultas
     * de um médico. O médico é extraído do Optional retornado pelo repositório e enviado à view,
     * para que os seus dados apareçam no cabeçalho da página
     */
    @GetMapping("/medico/{id}")
    public ModelAndView consultaMedico(@PathVariable("id") Long id, @RequestParam(defaultValue = "0") int page, @RequestParam(required = false) Integer tam,
                                       ModelMap model, RedirectAttributes attributes) {
        Medico medico = medicoRepository.findById(id).orElse(null);

        if(medico == null) { // ID que não existe
            attributes.addFlashAttribute("erro", "Médico não encontrado");
            return new ModelAndView("redirect:/consultas/list");
        }

        List<Consulta> todasConsultas = new ArrayList<>(medicoRepository.findConsultasById(id));
        todasConsultas.sort(Comparator.comparing(Consulta::getData).reversed()); // Do mais recente para o mais antigo
        Paginacao<Consulta> pagina = new Paginacao<>(todasConsultas, page, tam, 10).comFiltros();
        model.addAttribute("consultas", todasConsultas); // Todas (para os totais)
        model.addAttribute("consultasPagina", pagina.getItens()); // Só as da página, para as linhas da tabela
        model.addAttribute("pagina", pagina);
        model.addAttribute("medico", medico); // Para a view mostrar os dados do médico
        return new ModelAndView("consultas/detalhes", model);
    }

    /**
     * Exibe as consultas do paciente ou do médico que está logado. O usuário logado é entregue
     * pelo Spring Security (@AuthenticationPrincipal)
     */
    @GetMapping("/minhas")
    public ModelAndView minhasConsultas(@RequestParam(defaultValue = "0") int page, @RequestParam(required = false) Integer tam,
                                        @AuthenticationPrincipal UserDetails usuarioLogado, ModelMap model, RedirectAttributes attributes) {
        Paciente paciente = pacienteRepository.findByLogin(usuarioLogado.getUsername());

        if (paciente != null) {
            return consultaPaciente(paciente.getId(), page, tam, usuarioLogado, model, attributes);
        }

        Medico medico = medicoRepository.findByLogin(usuarioLogado.getUsername());
        if (medico == null) {
            throw new IllegalArgumentException("Nenhuma pessoa vinculada a este usuário");
        }

        return consultaMedico(medico.getId(), page, tam, model, attributes);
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
