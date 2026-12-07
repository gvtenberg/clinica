package br.edu.ifto.clinica.controller;

import br.edu.ifto.clinica.model.entity.Paciente;
import br.edu.ifto.clinica.model.entity.PessoaFisica;
import br.edu.ifto.clinica.model.entity.Usuario;
import br.edu.ifto.clinica.model.repository.PessoaFisicaRepository;
import br.edu.ifto.clinica.model.repository.UsuarioRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.SecureRandom;
import java.time.LocalDate;

/**
 * Recuperação de usuário e senha, em três partes:
 * 1. /recuperar (público): nome, CPF e data de nascimento mostram o nome de usuário. A senha NÃO é redefinida online,
 *    porque esses dados não são secretos; a pessoa é orientada a ir à clínica
 * 2. /usuarios/redefinir/{id} (secretário e administrador): confere os documentos e gera uma senha temporária
 * 3. /trocar-senha: quem entra com a senha temporária é obrigado a criar uma nova (ObrigaTrocaSenhaInterceptor)
 */
@Controller
public class SenhaController {

    private static final String LETRAS = "abcdefghjkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789"; // Sem letras parecidas (l, 1, O, 0)

    private final PessoaFisicaRepository pessoaFisicaRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public SenhaController(PessoaFisicaRepository pessoaFisicaRepository, UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.pessoaFisicaRepository = pessoaFisicaRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/recuperar")
    public String recuperarForm() {
        return "recuperar";
    }

    /**
     * Confere nome, CPF e nascimento. Se baterem, mostra o nome de usuário e a orientação para a senha.
     * A resposta de erro é sempre a mesma, para não revelar quais CPFs existem
     */
    @PostMapping("/recuperar")
    public ModelAndView recuperar(@RequestParam(required = false) String nome, @RequestParam(required = false) String cpf,
                                  @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate nascimento, ModelMap model) {
        PessoaFisica pessoa = null;
        if(nome != null && cpf != null && nascimento != null) {
            String digitos = cpf.replaceAll("\\D", "");
            if(digitos.length() == 11)
                pessoa = pessoaFisicaRepository.findByCpf(digitos.substring(0, 3) + "." + digitos.substring(3, 6) + "." + digitos.substring(6, 9) + "-" + digitos.substring(9));
        }

        if(pessoa == null || pessoa.getUsuario() == null || !pessoa.getNome().trim().equalsIgnoreCase(nome.trim()) || !pessoa.getDataNascimento().equals(nascimento)) {
            model.addAttribute("erro", "Os dados não conferem com nenhum cadastro. Confira o nome completo, o CPF e a data de nascimento.");
            return new ModelAndView("recuperar", model);
        }

        model.addAttribute("usuarioEncontrado", pessoa.getUsuario().getUsuario());

        // Com e-mail cadastrado: gera o link de redefinição (vale 1 hora) e o envia. Sem e-mail, só a orientação de ir à clínica
        String email = pessoa.getEmail();
        if(email != null && !email.isBlank()) {
            Usuario usuario = pessoa.getUsuario();
            usuario.setTokenRedefinicao(java.util.UUID.randomUUID().toString().replace("-", ""));
            usuario.setTokenValidoAte(java.time.LocalDateTime.now().plusHours(1));
            usuarioRepository.save(usuario);
            enviaEmail(email, "http://localhost:8080/redefinir-senha?token=" + usuario.getTokenRedefinicao());
            model.addAttribute("emailMascarado", mascara(email));
        }
        return new ModelAndView("recuperar", model);
    }

    /**
     * Envio do e-mail. O sistema ainda não tem servidor de e-mail (SMTP) configurado: por enquanto o link aparece
     * no console do servidor. Para enviar de verdade, troque o conteúdo deste método pelo JavaMailSender do Spring
     */
    private void enviaEmail(String destino, String link) {
        System.out.println("[E-MAIL] Para: " + destino + " | Link para redefinir a senha (vale 1 hora): " + link);
    }

    /** Mostra só o começo do e-mail (ex.: an***@email.com) para não expor o endereço inteiro na tela */
    private String mascara(String email) {
        int arroba = email.indexOf('@');
        if(arroba < 1)
            return email;
        return email.substring(0, Math.min(2, arroba)) + "***" + email.substring(arroba);
    }

    /**
     * Abre o link recebido por e-mail: se o código for válido, mostra o formulário da nova senha
     */
    @GetMapping("/redefinir-senha")
    public ModelAndView redefinirForm(@RequestParam(required = false) String token, ModelMap model) {
        model.addAttribute("token", token);
        if(usuarioDoToken(token) == null)
            model.addAttribute("erro", "Este link é inválido ou já venceu. Peça um novo em \"Esqueci meu usuário ou minha senha\".");
        return new ModelAndView("redefinir-senha", model);
    }

    @PostMapping("/redefinir-senha")
    public ModelAndView redefinirSenha(@RequestParam(required = false) String token, @RequestParam(required = false) String senha,
                                       @RequestParam(required = false) String confirmacao, ModelMap model, RedirectAttributes attributes) {
        Usuario usuario = usuarioDoToken(token);
        model.addAttribute("token", token);
        if(usuario == null) {
            model.addAttribute("erro", "Este link é inválido ou já venceu. Peça um novo em \"Esqueci meu usuário ou minha senha\".");
            return new ModelAndView("redefinir-senha", model);
        }
        if(senha == null || senha.length() < 4 || senha.length() > 50) {
            model.addAttribute("erro", "A nova senha deve ter de 4 a 50 caracteres");
            return new ModelAndView("redefinir-senha", model);
        }
        if(!senha.equals(confirmacao)) {
            model.addAttribute("erro", "A confirmação não é igual à nova senha");
            return new ModelAndView("redefinir-senha", model);
        }

        usuario.setSenha(passwordEncoder.encode(senha));
        usuario.setTrocarSenha(false);
        usuario.setTokenRedefinicao(null); // O link só vale uma vez
        usuario.setTokenValidoAte(null);
        usuarioRepository.save(usuario);
        attributes.addFlashAttribute("sucesso", "Senha alterada com sucesso. Entre com a nova senha.");
        return new ModelAndView("redirect:/login");
    }

    private Usuario usuarioDoToken(String token) {
        if(token == null || token.isBlank())
            return null;
        Usuario usuario = usuarioRepository.findByTokenRedefinicao(token);
        if(usuario == null || usuario.getTokenValidoAte() == null || usuario.getTokenValidoAte().isBefore(java.time.LocalDateTime.now()))
            return null;
        return usuario;
    }

    /**
     * Gera uma senha temporária para uma pessoa. O secretário redefine só a senha de pacientes; o administrador, a de qualquer pessoa.
     * A senha aparece uma única vez na tela de quem redefiniu, e a pessoa precisa trocá-la no primeiro acesso
     */
    @PostMapping("/usuarios/redefinir/{id}")
    public ModelAndView redefinir(@PathVariable("id") Long id, Authentication autenticacao,
                                  @RequestHeader(value = "Referer", required = false) String referer, RedirectAttributes attributes) {
        PessoaFisica pessoa = pessoaFisicaRepository.findById(id).orElse(null);
        boolean admin = autenticacao.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        String destino = (referer != null && referer.contains("/medicos")) ? "redirect:/medicos/list"
                : (referer != null && referer.contains("/secretarios")) ? "redirect:/secretarios/list" : "redirect:/pacientes/list";

        if(pessoa == null || pessoa.getUsuario() == null) {
            attributes.addFlashAttribute("erro", "Cadastro não encontrado");
        } else if(!admin && !(pessoa instanceof Paciente)) {
            attributes.addFlashAttribute("erro", "O secretário só redefine a senha de pacientes");
        } else {
            SecureRandom aleatorio = new SecureRandom();
            StringBuilder senha = new StringBuilder();
            for(int i = 0; i < 8; i++)
                senha.append(LETRAS.charAt(aleatorio.nextInt(LETRAS.length())));

            Usuario usuario = pessoa.getUsuario();
            usuario.setSenha(passwordEncoder.encode(senha));
            usuario.setTrocarSenha(true);
            usuarioRepository.save(usuario);
            attributes.addFlashAttribute("sucesso", "Senha temporária de " + pessoa.getNome() + " (usuário " + usuario.getUsuario() + "): " + senha
                    + ". Anote e entregue à pessoa; ela precisará criar uma nova senha no primeiro acesso. Esta senha não aparece de novo.");
        }
        return new ModelAndView(destino);
    }

    @GetMapping("/trocar-senha")
    public String trocarSenhaForm() {
        return "trocar-senha";
    }

    @PostMapping("/trocar-senha")
    public ModelAndView trocarSenha(@RequestParam(required = false) String senha, @RequestParam(required = false) String confirmacao,
                                    Authentication autenticacao, ModelMap model, RedirectAttributes attributes) {
        String erro = null;
        if(senha == null || senha.length() < 4 || senha.length() > 50)
            erro = "A nova senha deve ter de 4 a 50 caracteres";
        else if(!senha.equals(confirmacao))
            erro = "A confirmação não é igual à nova senha";

        if(erro != null) {
            model.addAttribute("erro", erro);
            return new ModelAndView("trocar-senha", model);
        }

        Usuario usuario = usuarioRepository.findByUsuario(autenticacao.getName());
        usuario.setSenha(passwordEncoder.encode(senha));
        usuario.setTrocarSenha(false);
        usuarioRepository.save(usuario);
        attributes.addFlashAttribute("sucesso", "Senha alterada com sucesso");
        return new ModelAndView("redirect:/");
    }
}
