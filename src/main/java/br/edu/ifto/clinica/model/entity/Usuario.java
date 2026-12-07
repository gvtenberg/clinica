package br.edu.ifto.clinica.model.entity;

import br.edu.ifto.clinica.model.validation.Cadastro;
import br.edu.ifto.clinica.model.validation.Edicao;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

/**
 * Conta de acesso ao sistema, com o nome de usuário, a senha codificada e os perfis.
 * Cada paciente, médico ou secretário tem uma conta
 *
 * @Entity indica ao JPA que a classe deve ser mapeada para uma tabela do banco de dados
 */
@Entity
public class Usuario {

    /**
     * @Id define o atributo como chave primária da entidade.
     * @GeneratedValue com estratégia IDENTITY delega ao banco de dados a geração do valor,
     * por meio de coluna autoincremento
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * O nome de usuário é obrigatório só no cadastro (grupo Cadastro), pois não é alterado na edição.
     * unique = true impede, no banco, duas contas com o mesmo nome de usuário.
     * @Pattern exige pelo menos uma letra e aceita só letras, números, ponto e sublinhado. Assim o usuário
     * nunca se confunde com um e-mail (que tem @) ou com um CPF (que só tem números), já que os três entram no login
     */
    @NotBlank(message = "O usuário é obrigatório", groups = Cadastro.class)
    @Size(max = 50, message = "O usuário deve ter no máximo 50 caracteres", groups = Cadastro.class)
    @Pattern(regexp = "^[a-zA-Z0-9._]*[a-zA-Z][a-zA-Z0-9._]*$", groups = Cadastro.class,
            message = "O usuário deve ter pelo menos uma letra e só pode ter letras, números, ponto e sublinhado")
    @Column(unique = true, nullable = false)
    private String usuario;

    /**
     * A senha é obrigatória no cadastro. Na edição pode ficar em branco, e então a senha atual é mantida.
     * A coluna tem 100 caracteres porque guarda o hash, que é maior que a senha digitada
     */
    @NotBlank(message = "A senha é obrigatória", groups = Cadastro.class)
    @Size(max = 50, message = "A senha deve ter no máximo 50 caracteres", groups = {Cadastro.class, Edicao.class})
    @Column(nullable = false, length = 100)
    private String senha; // Guardada como hash BCrypt, nunca em texto puro

    /**
     * Conta inativa não consegue entrar no sistema (UsuarioDetailsService)
     */
    private boolean ativo = true;

    /**
     * true depois que a clínica redefine a senha (senha temporária): no próximo acesso, a pessoa é levada à tela
     * de troca de senha e não usa o sistema antes de criar uma nova
     */
    @org.hibernate.annotations.ColumnDefault("false")
    @Column(nullable = false)
    private boolean trocarSenha;

    /**
     * Código aleatório do link de redefinição de senha ("Esqueci minha senha") e até quando ele vale.
     * Depois de usado ou vencido, volta a ser nulo
     */
    @Column(length = 64)
    private String tokenRedefinicao;
    private java.time.LocalDateTime tokenValidoAte;

    /**
     * @ManyToMany: um usuário pode ter vários perfis, e um perfil pode pertencer a vários usuários.
     * @JoinTable define a tabela de ligação usuario_perfil e as suas duas chaves estrangeiras
     */
    @ManyToMany
    @JoinTable(name = "usuario_perfil",
            joinColumns = @JoinColumn(name = "usuario_id"),
            inverseJoinColumns = @JoinColumn(name = "perfil_id"))
    private List<Perfil> perfis = new ArrayList<>();

    public Usuario() {}

    public Usuario(String usuario, String senha) {
        this.usuario = usuario;
        this.senha = senha;
    }

    /**
     * Adiciona um perfil à conta, usado ao criar a conta no cadastro
     */
    public void adicionarPerfil(Perfil perfil) {
        perfis.add(perfil);
        perfil.getUsuarios().add(this);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }
    public String getSenha() { return senha; }
    public void setSenha(String senha) { this.senha = senha; }
    public String getTokenRedefinicao() { return tokenRedefinicao; }
    public void setTokenRedefinicao(String tokenRedefinicao) { this.tokenRedefinicao = tokenRedefinicao; }
    public java.time.LocalDateTime getTokenValidoAte() { return tokenValidoAte; }
    public void setTokenValidoAte(java.time.LocalDateTime tokenValidoAte) { this.tokenValidoAte = tokenValidoAte; }
    public boolean isTrocarSenha() { return trocarSenha; }
    public void setTrocarSenha(boolean trocarSenha) { this.trocarSenha = trocarSenha; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
    public List<Perfil> getPerfis() { return perfis; }
}