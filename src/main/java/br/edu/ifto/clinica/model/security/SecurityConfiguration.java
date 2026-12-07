package br.edu.ifto.clinica.model.security;

import static org.springframework.security.config.Customizer.withDefaults;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configuração do Spring Security. Define quais páginas cada perfil pode acessar e como é feito o login
 */
@Configuration // Classe de configuração
@EnableWebSecurity // Indica que serão definidas configurações personalizadas de segurança
public class SecurityConfiguration {

    /**
     * @param http objeto fornecido pelo Spring para configurar a segurança das requisições HTTP
     * @return a cadeia de filtros de segurança aplicada a todas as requisições.
     * As regras são avaliadas na ordem em que aparecem e a primeira que corresponder é aplicada.
     * Por isso, as regras mais específicas (como /pacientes/remove/**) vêm antes das mais gerais
     * (como /pacientes/**), e anyRequest() fica por último
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        // Arquivos estáticos acessíveis sem login
                        .requestMatchers("/error").permitAll() // Páginas de erro (error/4xx.html, 5xx.html...) também para quem não fez login
                        .requestMatchers("/css/**", "/js/**", "/images/**").permitAll() // O "/" foi retirado daqui para que o visitante seja levado direto à tela de login

                        // Páginas públicas: informações da clínica e recuperação do nome de usuário
                        .requestMatchers("/privacidade", "/termos", "/contato", "/recuperar", "/redefinir-senha").permitAll()

                        // Troca de senha (qualquer pessoa logada) e redefinição de senha pela clínica
                        .requestMatchers("/trocar-senha").authenticated()
                        .requestMatchers("/usuarios/redefinir/**").hasAnyRole("SECRETARIO", "ADMIN")

                        // Chamar para a frente: o médico (os seus), o secretário e o administrador
                        .requestMatchers("/agendamentos/antecipar/**").hasAnyRole("MEDICO", "SECRETARIO", "ADMIN")

                        // O paciente pode fazer o próprio cadastro, sem login
                        .requestMatchers("/pacientes/form").permitAll()
                        .requestMatchers(HttpMethod.POST, "/pacientes/save").permitAll()

                        // Cada médico ou paciente vê somente as próprias consultas
                        .requestMatchers("/consultas/minhas").hasAnyRole("MEDICO", "PACIENTE")

                        // Todos os perfis veem os agendamentos (cada um os seus), mas o médico não agenda, não confirma nem cancela
                        .requestMatchers("/agendamentos/list").hasAnyRole("PACIENTE", "MEDICO", "SECRETARIO", "ADMIN")

                        // A falta é marcada pela equipe: o médico (nos seus horários), o secretário e o administrador
                        .requestMatchers("/agendamentos/faltou/**").hasAnyRole("MEDICO", "SECRETARIO", "ADMIN")
                        .requestMatchers("/agendamentos/**").hasAnyRole("PACIENTE", "SECRETARIO", "ADMIN")

                        // Todos os perfis veem os horários livres (a tela e os eventos em JSON do calendário),
                        // mas somente médico, secretário e admin geram e excluem
                        .requestMatchers("/agenda/list", "/agenda/eventos").hasAnyRole("PACIENTE", "MEDICO", "SECRETARIO", "ADMIN")
                        .requestMatchers("/agenda/**").hasAnyRole("MEDICO", "SECRETARIO", "ADMIN")

                        // A chegada é registrada pelo médico (nos seus horários), pelo secretário e pelo administrador
                        .requestMatchers("/consultas/chegada/**").hasAnyRole("MEDICO", "SECRETARIO", "ADMIN")

                        // A consulta é aberta por todos os perfis (o paciente e o médico só as suas, conferido no ConsultaController).
                        // A observação é escrita pelo médico (nas suas), pelo secretário e pelo administrador
                        .requestMatchers("/consultas/edit/**").hasAnyRole("PACIENTE", "MEDICO", "SECRETARIO", "ADMIN")
                        .requestMatchers("/consultas/update", "/consultas/atender/**", "/consultas/chamar/**").hasAnyRole("MEDICO", "SECRETARIO", "ADMIN")

                        // O médico também abre a página de um paciente (dados e todas as consultas, inclusive com outros médicos),
                        // mas só dos seus pacientes, conferido no ConsultaController
                        .requestMatchers("/consultas/paciente/**").hasAnyRole("MEDICO", "SECRETARIO", "ADMIN")

                        // Somente o administrador exclui consultas
                        .requestMatchers("/consultas/remove/**").hasRole("ADMIN")

                        // As consultas são gerenciadas pelo secretário e pelo administrador
                        .requestMatchers("/consultas/**").hasAnyRole("SECRETARIO", "ADMIN")

                        // Somente o administrador exclui pacientes
                        .requestMatchers("/pacientes/remove/**").hasRole("ADMIN")
                        .requestMatchers("/pacientes/**").hasAnyRole("SECRETARIO", "ADMIN")

                        // O secretário apenas consulta a lista de médicos
                        .requestMatchers("/medicos/list").hasAnyRole("SECRETARIO", "ADMIN")
                        .requestMatchers("/medicos/**").hasRole("ADMIN")

                        // Somente o administrador gerencia secretários
                        .requestMatchers("/secretarios/**").hasRole("ADMIN")
                        
                        .anyRequest().authenticated() // As demais requisições exigem usuário autenticado
                )
                .formLogin(form -> form
                        .loginPage("/login") // Endereço da página de login do sistema (LoginController)
                        .defaultSuccessUrl("/") // Sem o "true", volta para a página que o usuário tentou acessar antes do login
                        .permitAll() // A página de login é acessível sem autenticação
                )
                .headers(h -> h.frameOptions(f -> f.sameOrigin())) // Só páginas do próprio sistema podem abrir outra em um iframe (cadastro rápido de paciente)
                .httpBasic(withDefaults()) // Autenticação básica (usuário e senha no cabeçalho HTTP)
                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout")
                        .permitAll()
                )
                .rememberMe(withDefaults()); // Mantém o usuário autenticado depois de fechar o navegador ("Lembrar de mim")
        return http.build();
    }

    /**
     * Instancia o codificador BCrypt e deixa seu controle sob responsabilidade do Spring.
     * Sempre que o Spring Security precisar codificar ou comparar uma senha, utilizará este bean
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}