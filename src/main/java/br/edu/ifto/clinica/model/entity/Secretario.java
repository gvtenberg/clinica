package br.edu.ifto.clinica.model.entity;

import jakarta.persistence.Entity;

import java.io.Serializable;

/**
 * Entidade que representa o secretário, herdando os dados pessoais de PessoaFisica e a conta de Pessoa
 *
 * @Entity indica ao JPA que a classe deve ser mapeada para uma tabela do banco de dados
 */
@Entity
public class Secretario extends PessoaFisica implements Serializable {
    /**
     * O secretário não tem atributos próprios, pois todos os dados vêm de PessoaFisica e Pessoa
     */
    public Secretario() {}
}