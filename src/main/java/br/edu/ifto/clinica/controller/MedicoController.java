package br.edu.ifto.clinica.controller;

import br.edu.ifto.clinica.model.entity.Medico;
import br.edu.ifto.clinica.model.entity.Perfil;
import br.edu.ifto.clinica.model.entity.PessoaFisica;
import br.edu.ifto.clinica.model.entity.Usuario;
import br.edu.ifto.clinica.model.repository.MedicoRepository;
import br.edu.ifto.clinica.model.repository.PerfilRepository;
import br.edu.ifto.clinica.model.repository.PessoaFisicaRepository;
import br.edu.ifto.clinica.model.repository.UsuarioRepository;
import br.edu.ifto.clinica.model.validation.Cadastro;
import br.edu.ifto.clinica.model.validation.Edicao;
import jakarta.validation.groups.Default;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.validation.BindingResult;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Cadastro, listagem, edição e exclusão de médicos.
 * A anotação @Controller indica que a classe trata requisições web, @RequestMapping define o prefixo
 * comum às suas URLs e @Transactional executa cada método dentro de uma transação
 */
@Transactional
@Controller
@RequestMapping("medicos")
public class MedicoController {

    private final MedicoRepository medicoRepository;
    private final PerfilRepository perfilRepository;
    private final PasswordEncoder passwordEncoder;
    private final UsuarioRepository usuarioRepository;
    private final PessoaFisicaRepository pessoaFisicaRepository;

    /**
     * Como a classe tem apenas um construtor, o Spring o utiliza para entregar os repositórios,
     * sem que seja necessário criá-los com new
     */
    public MedicoController(MedicoRepository medicoRepository, PerfilRepository perfilRepository,
                            PasswordEncoder passwordEncoder, UsuarioRepository usuarioRepository,
                            PessoaFisicaRepository pessoaFisicaRepository) {
        this.medicoRepository = medicoRepository;
        this.perfilRepository = perfilRepository;
        this.passwordEncoder = passwordEncoder;
        this.usuarioRepository = usuarioRepository;
        this.pessoaFisicaRepository = pessoaFisicaRepository;
    }

    /**
     * Lista de especialidades para o select do formulário. O método com @ModelAttribute é executado
     * antes de cada método deste controller e coloca a lista no modelo com o nome "especialidades".
     * Assim, ela aparece também quando o formulário volta com erro de validação
     */
    @ModelAttribute("especialidades")
    public Medico.Especialidade[] especialidades() {
        return Medico.Especialidade.values();
    }

    /**
     * Abre o formulário de cadastro. O Spring adiciona o objeto vazio ao modelo com o nome "medico",
     * o mesmo usado no th:object do formulário. Sem ele, o Thymeleaf não conseguiria vincular os campos
     */
    @GetMapping("/form")
    public ModelAndView form(Medico medico, ModelMap model) {
        return new ModelAndView("medicos/form", model);
    }

    /**
     * Lista todos os médicos. O ModelMap leva os dados do controller para a view
     */
    @GetMapping("/list")
    public ModelAndView listar(ModelMap model) {
        model.addAttribute("medicos", medicoRepository.findAll());
        return new ModelAndView("medicos/list", model);
    }

    /**
     * Salva um novo cadastro. @PostMapping atende requisições POST, usadas no envio de dados que
     * alteram a aplicação. @Validated verifica as restrições declaradas na entidade, e o BindingResult,
     * que guarda o resultado dessa verificação, deve vir logo depois do objeto validado.
     * Em caso de erro, o formulário é exibido novamente com os dados digitados e as mensagens
     */
    @PostMapping("/save")
    public ModelAndView save(@Validated({Default.class, Cadastro.class}) Medico medico, BindingResult result, ModelMap model, RedirectAttributes attributes) {
        medico.setId(null); // Novo cadastro: ignora um id enviado pelo formulário (F12), que pularia a conferência de CPF e e-mail repetidos
        validaCpf(medico, result);
        validaEmail(medico, result);
        validaIdade(medico, result);
        validaUsuario(medico, result);

        if(result.hasErrors())
            return new ModelAndView("medicos/form", model); // Retorna ao formulário com os dados preenchidos

        criarConta(medico);
        medicoRepository.save(medico);
        attributes.addFlashAttribute("sucesso", "Médico(a) '" + medico.getNome() + "' cadastrado(a) com sucesso!");
        return new ModelAndView("redirect:/medicos/list");
    }

    /**
     * Grava as alterações. A validação também é feita aqui, pois sem ela um campo esvaziado só seria
     * detectado pelo banco, gerando um erro interno em vez de uma mensagem no formulário.
     * Como o objeto já tem id, o método save() do repositório faz a atualização (merge)
     */
    @PostMapping("/update")
    public ModelAndView update(@Validated({Default.class, Edicao.class}) Medico medico, BindingResult result, ModelMap model, RedirectAttributes attributes) {
        // Sem id, ou com um id que não existe (formulário alterado pelo F12, por exemplo), o findById do atualizarConta daria erro 500
        if(medico.getId() == null || !medicoRepository.existsById(medico.getId())) {
            attributes.addFlashAttribute("erro", "Médico não encontrado");
            return new ModelAndView("redirect:/medicos/list");
        }

        validaCpf(medico, result);
        validaEmail(medico, result);
        validaIdade(medico, result);

        if(result.hasErrors())
            return new ModelAndView("medicos/form", model);

        atualizarConta(medico);
        medicoRepository.save(medico);
        attributes.addFlashAttribute("sucesso", "Dados do(a) Médico(a) '" + medico.getNome() + "' atualizados com sucesso");
        return new ModelAndView("redirect:/medicos/list");
    }

    /**
     * Exclui o médico. Antes, verifica se ele tem consultas ou horários na agenda,
     * para não violar a integridade referencial do banco.
     * @PathVariable pega o valor que vem na própria URL. A mensagem segue para a listagem
     * pelo RedirectAttributes, que a mantém depois do redirect
     */
    @PostMapping("/remove/{id}") // POST é mais seguro que GET para alterar dados
    public ModelAndView remove(@PathVariable("id") Long id, RedirectAttributes attributes) {
        Optional<Medico> medicoOptional = medicoRepository.findById(id); // Antes de excluir, o médico é buscado para conferir se tem consultas e evitar o erro ConstraintViolationException

        if(medicoOptional.isEmpty()){
            attributes.addFlashAttribute("erro", "Erro ao remover o médico com id = " + id);
            return new ModelAndView("redirect:/medicos/list");
        }

        Medico medico = medicoOptional.get();
        if(!medico.getConsultas().isEmpty()){
            attributes.addFlashAttribute("erro", "Médico(a) '" + medico.getNome() + "' possui consultas e não pode ser excluído(a)");
        } else if (!medico.getAgendas().isEmpty()) {
            attributes.addFlashAttribute("erro", "Médico(a) " + medico.getNome() + " possui horários na agenda e não pode ser excluído(a)");
        } else {
            medicoRepository.deleteById(id);
            attributes.addFlashAttribute("sucesso", "Médico(a) com id = " + id + " removido(a) com sucesso");
        }

        return new ModelAndView("redirect:/medicos/list");
    }

    /**
     * Abre o formulário preenchido com os dados do registro. É o mesmo formulário do cadastro,
     * e a view usa o id do objeto para decidir se envia os dados para /save ou para /update
     */
    @GetMapping("/edit/{id}")
    public ModelAndView edit(@PathVariable("id") Long id, ModelMap model, RedirectAttributes attributes) {
        Medico medico = medicoRepository.findById(id).orElse(null);

        if(medico == null){ // ID que não existe
            attributes.addFlashAttribute("erro", "Médico não encontrado");
            return new ModelAndView("redirect:/medicos/list");
        }

        model.addAttribute("medico", medico);
        return new ModelAndView("medicos/form", model);
    }

    /**
     * Cria a conta de acesso com o perfil inicial e a senha codificada.
     * Do formulário, aproveita apenas o usuário e a senha
     */
    private void criarConta(Medico medico) {
        Perfil perfil = perfilRepository.findByNome("MEDICO");
        if (perfil == null) {
            throw new IllegalArgumentException("Perfil MEDICO não encontrado");
        }

        Usuario digitado = medico.getUsuario();
        Usuario conta = new Usuario(digitado.getUsuario(), passwordEncoder.encode(digitado.getSenha()));
        conta.adicionarPerfil(perfil);
        medico.setId(null); // Assim o cadastro não sobrescreve uma pessoa existente
        medico.setUsuario(conta);
    }

    /**
     * Na edição, mantém a conta que está no banco e troca a senha somente se uma nova foi digitada
     */
    private void atualizarConta(Medico medico) {
        Usuario conta = medicoRepository.findById(medico.getId()).orElseThrow().getUsuario();
        Usuario digitado = medico.getUsuario();

        if (conta != null && digitado != null && digitado.getSenha() != null && !digitado.getSenha().isBlank()) {
            conta.setSenha(passwordEncoder.encode(digitado.getSenha()));
        }

        medico.setUsuario(conta);
    }

    /**
     * Registra erro se o CPF pertence a outro paciente, médico ou secretário.
     * Na edição, o próprio registro não é considerado repetido
     */
    private void validaCpf(Medico medico, BindingResult result) {
        PessoaFisica existente = pessoaFisicaRepository.findByCpf(medico.getCpf());
        if (existente != null && !existente.getId().equals(medico.getId())) {
            result.rejectValue("cpf", "cpf.duplicado", "Este CPF já está cadastrado");
        }
    }

    /**
     * Registra erro se o e-mail pertence a outro paciente, médico ou secretário, porque o e-mail entra no login.
     * Na edição, o próprio registro não é considerado repetido
     */
    private void validaEmail(Medico medico, BindingResult result) {
        PessoaFisica existente = pessoaFisicaRepository.findByEmailIgnoreCase(medico.getEmail());
        if (existente != null && !existente.getId().equals(medico.getId())) {
            result.rejectValue("email", "email.duplicado", "Este e-mail já está cadastrado");
        }
    }

    /**
     * Registra erro se o nome de usuário já pertence a outra conta
     */
    private void validaUsuario(Medico medico, BindingResult result) {
        if (medico.getUsuario() != null && usuarioRepository.findByUsuario(medico.getUsuario().getUsuario()) != null) {
            result.rejectValue("usuario.usuario", "usuario.duplicado", "Este usuário já está em uso");
        }
    }

    /**
     * Registra erro se a pessoa tem menos de 18 anos
     */
    private void validaIdade(Medico medico, BindingResult result) {
        LocalDate nascimento = medico.getDataNascimento();
        if (nascimento != null && nascimento.isAfter(LocalDate.now().minusYears(18))) {
            result.rejectValue("dataNascimento", "idade.minima", "O(A) médico(a) deve ter 18 anos ou mais");
        }
    }
}
