package br.edu.ifto.clinica;

import br.edu.ifto.clinica.model.security.ObrigaTrocaSenhaInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configuração do Spring MVC. A anotação @Configuration indica ao Spring que esta é uma classe
 * de configuração, e a interface WebMvcConfigurer permite personalizar o comportamento do MVC
 * @author fagno
 */
@Configuration
public class ConfiguracaoSpringMvc implements WebMvcConfigurer {

    private final ObrigaTrocaSenhaInterceptor obrigaTrocaSenha;

    public ConfiguracaoSpringMvc(ObrigaTrocaSenhaInterceptor obrigaTrocaSenha) {
        this.obrigaTrocaSenha = obrigaTrocaSenha;
    }

    /**
     * Registra o interceptor que leva ao formulário de troca de senha quem entrou com uma senha temporária
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(obrigaTrocaSenha);
    }

    /**
     * Registra controllers automáticos, que apenas exibem uma view sem a necessidade de um controller próprio.
     * As linhas comentadas abaixo foram usadas nas aulas. Desde a Atividade 9, a página inicial é atendida
     * pelo HomeController, porque passou a exibir dados do banco
     */
    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
//        registry.addViewController("/").setViewName("redirect:/consultas/list");
//        registry.addRedirectViewController("/","/consultas/list");
//        registry.addViewController("/").setViewName("forward:/consultas/list");
//        registry.addViewController("/").setViewName("/home"); // Na Atividade 9, a página inicial passou a exibir dados e agora é atendida pelo HomeController
    }
}
