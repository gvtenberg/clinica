package br.edu.ifto.clinica;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configuração do Spring MVC. A anotação @Configuration indica ao Spring que esta é uma classe
 * de configuração, e a interface WebMvcConfigurer permite personalizar o comportamento do MVC
 * @author fagno
 */
@Configuration
public class ConfiguracaoSpringMvc implements WebMvcConfigurer {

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
