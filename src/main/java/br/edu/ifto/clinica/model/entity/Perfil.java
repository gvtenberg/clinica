package br.edu.ifto.clinica.model.entity;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Perfil de acesso de um usuário (ADMIN, SECRETARIO, MEDICO ou PACIENTE). Define o que cada pessoa pode fazer no sistema
 *
 * @Entity indica ao JPA que a classe deve ser mapeada para uma tabela do banco de dados
 */
@Entity
public class Perfil {

    /**
     * @Id define o atributo como chave primária da entidade.
     * @GeneratedValue com estratégia IDENTITY delega ao banco de dados a geração do valor,
     * por meio de coluna autoincremento
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * O nome é único, pois cada perfil existe uma só vez no banco
     */
    @Column(nullable = false, unique = true, length = 30)
    private String nome; // ADMIN, SECRETARIO, MEDICO ou PACIENTE, sem o prefixo ROLE_

    /**
     * @ManyToMany: um perfil pode pertencer a vários usuários, e um usuário pode ter vários perfis.
     * Com mappedBy, a tabela de ligação usuario_perfil é definida no atributo perfis da classe Usuario
     */
    @ManyToMany(mappedBy = "perfis")
    private List<Usuario> usuarios = new ArrayList<>();

    public Perfil() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public List<Usuario> getUsuarios() { return usuarios; }
}