package br.edu.ifto.clinica.model.entity;

import br.edu.ifto.clinica.model.validation.Cadastro;
import jakarta.persistence.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Entidade abstrata que serve de base para todas as pessoas do sistema, reunindo os dados de contato
 * comuns a PessoaFisica e PessoaJuridica.
 *
 * @Entity indica ao JPA que a classe faz parte do mapeamento de entidades do banco de dados.
 * @Inheritance com TABLE_PER_CLASS cria uma tabela para cada classe concreta (paciente, medico, secretario),
 * cada uma com todos os atributos herdados. Como Pessoa é abstrata, não existe tabela pessoa
 */
@Entity
@Inheritance(strategy = InheritanceType.TABLE_PER_CLASS)
public abstract class Pessoa {

    /**
     * @Id define o atributo como chave primária da entidade.
     * @GeneratedValue com estratégia AUTO delega ao Hibernate a escolha da estratégia, que neste caso é SEQUENCE.
     * A estratégia IDENTITY não pode ser usada com TABLE_PER_CLASS, porque o id precisa ser único entre todas as tabelas
     */
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    /**
     * O telefone deve seguir o formato: dois dígitos entre parênteses, espaço,
     * quatro ou cinco dígitos, hífen e quatro dígitos. Aceita telefone fixo, (63) 1234-5678,
     * e celular, (63) 99123-4567
     */
    @NotBlank(message = "O telefone é obrigatório")
    @Pattern(regexp = "\\(\\d{2}\\) \\d{4,5}-\\d{4}",
            message = "O telefone deve seguir o formato (63) 99123-4567 ou (63) 1234-5678")
    private String telefone;

    /**
     * O e-mail é obrigatório e precisa ser informado no formato nome@dominio.com.
     * Como entra no login, não pode se repetir. unique = true vale dentro de cada tabela (paciente, medico, secretario),
     * e o controller confere as três antes de salvar, como faz com o CPF
     */
    @NotBlank(message = "O e-mail é obrigatório")
    @Email(message = "O e-mail deve seguir o formato nome@dominio.com", regexp = "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,6}$")
    @Column(unique = true)
    private String email;

    /**
     * Conta de acesso da pessoa, obrigatória só no cadastro. @Valid valida também os campos do Usuario.
     * @OneToOne com cascade = ALL grava, altera e exclui a conta junto com a pessoa
     */
    @NotNull(message = "Informe os dados de acesso", groups = Cadastro.class)
    @Valid
    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "id_usuario", unique = true)
    private Usuario usuario;

    public Pessoa() {}

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    /**
     * @return só os números do telefone, para o link do WhatsApp (https://wa.me/55...)
     */
    public String getTelefoneNumeros() {
        return telefone == null ? "" : telefone.replaceAll("\\D", "");
    }

    public String getTelefone() {
        return telefone;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
