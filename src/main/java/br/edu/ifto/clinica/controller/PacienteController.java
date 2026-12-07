package br.edu.ifto.clinica.controller;

import br.edu.ifto.clinica.model.entity.Paciente;
import br.edu.ifto.clinica.model.entity.Perfil;
import br.edu.ifto.clinica.model.entity.PessoaFisica;
import br.edu.ifto.clinica.model.entity.Usuario;
import br.edu.ifto.clinica.model.repository.PacienteRepository;
import br.edu.ifto.clinica.model.repository.PerfilRepository;
import br.edu.ifto.clinica.model.repository.PessoaFisicaRepository;
import br.edu.ifto.clinica.model.repository.UsuarioRepository;
import br.edu.ifto.clinica.model.validation.Cadastro;
import br.edu.ifto.clinica.model.validation.Edicao;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.groups.Default;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.validation.BindingResult;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

/**
 * Cadastro, listagem, edição e exclusão de pacientes.
 * A anotação @Controller indica que a classe trata requisições web, @RequestMapping define o prefixo
 * comum às suas URLs e @Transactional executa cada método dentro de uma transação
 */
@Transactional
@Controller
@RequestMapping("pacientes")
public class PacienteController {

    private final PacienteRepository pacienteRepository;
    private final PerfilRepository perfilRepository;
    private final PasswordEncoder passwordEncoder;
    private final UsuarioRepository usuarioRepository;
    private final PessoaFisicaRepository pessoaFisicaRepository;

    /**
     * Como a classe tem apenas um construtor, o Spring o utiliza para entregar os repositórios,
     * sem que seja necessário criá-los com new
     */
    public PacienteController(PacienteRepository pacienteRepository, PerfilRepository perfilRepository,
                              PasswordEncoder passwordEncoder, UsuarioRepository usuarioRepository,
                              PessoaFisicaRepository pessoaFisicaRepository) {
        this.pacienteRepository = pacienteRepository;
        this.perfilRepository = perfilRepository;
        this.passwordEncoder = passwordEncoder;
        this.usuarioRepository = usuarioRepository;
        this.pessoaFisicaRepository = pessoaFisicaRepository;
    }

    /**
     * Abre o formulário de cadastro. O Spring adiciona o objeto vazio ao modelo com o nome "paciente",
     * o mesmo usado no th:object do formulário. Sem ele, o Thymeleaf não conseguiria vincular os campos
     */
    @GetMapping("/form")
    public ModelAndView form(Paciente paciente, ModelMap model) {
        return new ModelAndView("pacientes/form", model);
    }

    /**
     * Lista todos os pacientes. O ModelMap leva os dados do controller para a view
     */
    @GetMapping("/list")
    public ModelAndView listar(ModelMap model) {
        model.addAttribute("pacientes", pacienteRepository.findAll());
        return new ModelAndView("pacientes/list", model);
    }

    /**
     * Salva um novo cadastro. @PostMapping atende requisições POST, usadas no envio de dados que
     * alteram a aplicação. @Validated verifica as restrições declaradas na entidade, e o BindingResult,
     * que guarda o resultado dessa verificação, deve vir logo depois do objeto validado.
     * Em caso de erro, o formulário é exibido novamente com os dados digitados e as mensagens
     */
    @PostMapping("/save")
    public ModelAndView save(@Validated({Default.class, Cadastro.class}) Paciente paciente, BindingResult result, ModelMap model, RedirectAttributes attributes,
                             Authentication authentication, HttpServletRequest request,
                             @RequestParam(required = false) String aceite) throws ServletException {
        paciente.setId(null); // Novo cadastro: ignora um id enviado pelo formulário (F12), que pularia a conferência de CPF e e-mail repetidos
        validaCpf(paciente, result);
        validaEmail(paciente, result);
        validaUsuario(paciente, result);

        // O paciente que se cadastra sozinho precisa aceitar os Termos de uso e a Política de Privacidade (LGPD)
        if(!ehEquipe(authentication)) {
            if(aceite == null)
                result.reject("aceite", "Para se cadastrar, aceite os Termos de uso e a Política de Privacidade");
            else
                paciente.setAceiteTermosEm(java.time.LocalDateTime.now());
        }

        if(result.hasErrors())
            return new ModelAndView("pacientes/form", model); // Retorna ao formulário com os dados preenchidos

        String senhaDigitada = paciente.getUsuario().getSenha(); // Guardada antes de ser codificada em criarConta()
        criarConta(paciente);
        pacienteRepository.save(paciente);
        attributes.addFlashAttribute("sucesso", "Paciente '" + paciente.getNome() + "' cadastrado(a) com sucesso!");

        if(ehEquipe(authentication)) {
            attributes.addFlashAttribute("novoPacienteId", paciente.getId()); // O cadastro rápido (iframe) usa o id para escolher o paciente na tela de agendamento
            return new ModelAndView("redirect:/pacientes/list");
        }

        if(authentication == null) { // Se for um visitante, ele já entra no sistema com a conta que acabou de criar
            request.login(paciente.getUsuario().getUsuario(), senhaDigitada);
            request.changeSessionId(); // Gera um novo id de sessão após o login
        }

        return new ModelAndView("redirect:/");
    }

    /**
     * Grava as alterações. A validação também é feita aqui, pois sem ela um campo esvaziado só seria
     * detectado pelo banco, gerando um erro interno em vez de uma mensagem no formulário.
     * Como o objeto já tem id, o método save() do repositório faz a atualização (merge)
     */
    @PostMapping("/update")
    public ModelAndView update(@Validated({Default.class, Edicao.class}) Paciente paciente, BindingResult result, ModelMap model, RedirectAttributes attributes) {
        // Sem id, ou com um id que não existe (form alterado pelo F12, por exemplo), o findById do atualizarConta daria erro 500
        if(paciente.getId() == null || !pacienteRepository.existsById(paciente.getId())) {
            attributes.addFlashAttribute("erro", "Paciente não encontrado");
            return new ModelAndView("redirect:/pacientes/list");
        }

        validaCpf(paciente, result);
        validaEmail(paciente, result);

        if(result.hasErrors())
            return new ModelAndView("pacientes/form", model);

        atualizarConta(paciente);
        pacienteRepository.save(paciente);
        attributes.addFlashAttribute("sucesso", "Dados do(a) Paciente '" + paciente.getNome() + "' atualizados com sucesso");
        return new ModelAndView("redirect:/pacientes/list");
    }

    /**
     * Exclui o paciente. Antes, verifica se ele tem consultas ou agendamentos,
     * para não violar a integridade referencial do banco.
     * @PathVariable pega o valor que vem na própria URL. A mensagem segue para a listagem
     * pelo RedirectAttributes, que a mantém depois do redirect
     */
    @PostMapping("/remove/{id}") // POST é mais seguro que GET para alterar dados
    public ModelAndView remove(@PathVariable("id") Long id, RedirectAttributes attributes) {
        Optional<Paciente> pacienteOptional = pacienteRepository.findById(id); // Antes de excluir, o paciente é buscado para conferir se tem consultas e evitar o erro ConstraintViolationException

        if(pacienteOptional.isEmpty()){
            attributes.addFlashAttribute("erro", "Erro ao remover o paciente com id = " + id);
            return new ModelAndView("redirect:/pacientes/list");
        }

        Paciente paciente = pacienteOptional.get();
        if(!paciente.getConsultas().isEmpty()){
            attributes.addFlashAttribute("erro", "Paciente '" + paciente.getNome() + "' possui consultas e não pode ser excluído(a)");
        } else if(!paciente.getAgendamentos().isEmpty()){
            attributes.addFlashAttribute("erro", "Paciente '" + paciente.getNome() + "' possui agendamentos e não pode ser excluído(a)");
        } else {
            pacienteRepository.deleteById(id);
            attributes.addFlashAttribute("sucesso", "Paciente com id = " + id + " removido(a) com sucesso");
        }

        return new ModelAndView("redirect:/pacientes/list");
    }

    /**
     * Abre o formulário preenchido com os dados do registro. É o mesmo formulário do cadastro,
     * e a view usa o id do objeto para decidir se envia os dados para /save ou para /update
     */
    @GetMapping("/edit/{id}")
    public ModelAndView edit(@PathVariable("id") Long id, ModelMap model, RedirectAttributes attributes) {
        Paciente paciente = pacienteRepository.findById(id).orElse(null);

        if(paciente == null){ // ID que não existe
            attributes.addFlashAttribute("erro", "Paciente não encontrado");
            return new ModelAndView("redirect:/pacientes/list");
        }

        model.addAttribute("paciente", paciente);
        return new ModelAndView("pacientes/form", model);
    }

    /**
     * Cria a conta de acesso com o perfil inicial e a senha codificada.
     * Do formulário, aproveita apenas o usuário e a senha
     */
    private void criarConta(Paciente paciente) {
        Perfil perfil = perfilRepository.findByNome("PACIENTE");
        if (perfil == null) {
            throw new IllegalArgumentException("Perfil PACIENTE não encontrado");
        }

        Usuario digitado = paciente.getUsuario();
        Usuario conta = new Usuario(digitado.getUsuario(), passwordEncoder.encode(digitado.getSenha()));
        conta.adicionarPerfil(perfil);
        paciente.setId(null); // Assim o cadastro não sobrescreve uma pessoa existente
        paciente.setUsuario(conta);
    }

    /**
     * Retorna true se quem está cadastrando é secretário ou administrador.
     * O parâmetro authentication é null quando o cadastro é feito por um visitante
     */
    private boolean ehEquipe(Authentication authentication) {
        if (authentication == null) {
            return false;
        }

        for (GrantedAuthority authority : authentication.getAuthorities()) {
            if (authority.getAuthority().equals("ROLE_SECRETARIO") || authority.getAuthority().equals("ROLE_ADMIN")) {
                return true;
            }
        }

        return false;
    }

    /**
     * Na edição, mantém a conta que está no banco e troca a senha somente se uma nova foi digitada
     */
    private void atualizarConta(Paciente paciente) {
        Usuario conta = pacienteRepository.findById(paciente.getId()).orElseThrow().getUsuario();
        Usuario digitado = paciente.getUsuario();

        if (conta != null && digitado != null && digitado.getSenha() != null && !digitado.getSenha().isBlank()) {
            conta.setSenha(passwordEncoder.encode(digitado.getSenha()));
        }

        paciente.setUsuario(conta);
    }

    /**
     * Registra erro se o CPF pertence a outro paciente, médico ou secretário.
     * Na edição, o próprio registro não é considerado repetido
     */
    private void validaCpf(Paciente paciente, BindingResult result) {
        PessoaFisica existente = pessoaFisicaRepository.findByCpf(paciente.getCpf());
        if (existente != null && !existente.getId().equals(paciente.getId())) {
            result.rejectValue("cpf", "cpf.duplicado", "Este CPF já está cadastrado");
        }
    }

    /**
     * Registra erro se o e-mail pertence a outro paciente, médico ou secretário, porque o e-mail entra no login.
     * Na edição, o próprio registro não é considerado repetido
     */
    private void validaEmail(Paciente paciente, BindingResult result) {
        PessoaFisica existente = pessoaFisicaRepository.findByEmailIgnoreCase(paciente.getEmail());
        if (existente != null && !existente.getId().equals(paciente.getId())) {
            result.rejectValue("email", "email.duplicado", "Este e-mail já está cadastrado");
        }
    }

    /**
     * Registra erro se o nome de usuário já pertence a outra conta
     */
    private void validaUsuario(Paciente paciente, BindingResult result) {
        if (paciente.getUsuario() != null && usuarioRepository.findByUsuario(paciente.getUsuario().getUsuario()) != null) {
            result.rejectValue("usuario.usuario", "usuario.duplicado", "Este usuário já está em uso");
        }
    }
}
