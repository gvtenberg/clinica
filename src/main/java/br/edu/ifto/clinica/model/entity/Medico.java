package br.edu.ifto.clinica.model.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.io.Serializable;
import java.util.List;

/**
 * Entidade que representa o médico, conforme o diagrama de classes da atividade
 *
 * @Entity indica ao JPA que a classe deve ser mapeada para uma tabela do banco de dados
 * @Table define o nome da tabela correspondente
 */
@Entity
public class Medico extends PessoaFisica implements Serializable {

    @NotBlank(message = "O CRM é obrigatório")
    private String crm;

    /**
     * Valor padrão da consulta deste médico.
     * Ao cadastrar um horário na agenda (commit 2), o valor é copiado para o horário:
     * assim, mudar o valor do médico não altera os horários já cadastrados.
     * Com o tipo Double, o campo vazio é convertido para nulo e a mensagem de @NotNull é exibida
     */
    @NotNull(message = "O valor da consulta é obrigatório")
    @Positive(message = "O valor da consulta deve ser maior que zero")
    private Double valorConsulta;

    /**
     * Duração da consulta, em minutos. Também é copiada para cada horário da agenda
     */
    @NotNull(message = "A duração da consulta é obrigatória")
    @Positive(message = "A duração da consulta deve ser maior que zero")
    private Integer duracaoConsulta;

    /**
     * @OneToMany representa a multiplicidade 1 - 0..* do diagrama de classes: um médico
     * pode realizar várias consultas.
     * O atributo mappedBy indica que esta é a extremidade inversa da associação, ou seja,
     * a chave estrangeira está na tabela consulta, no atributo medico da classe Consulta.
     * O lado que contém a chave estrangeira é chamado de lado dono, e é o único capaz de
     * gravar a associação. Por isso, alterações feitas nesta coleção não chegam ao banco
     */
    @OneToMany(mappedBy = "medico")
    private List<Consulta> consultas;

    /**
     * Horários da agenda deste médico
     * A chave estrangeira fica na tabela agenda
     */
    @OneToMany(mappedBy = "medico")
    private List<Agenda> agendas;

    public Medico() {}

    /**
     * @return descrição textual do médico, reunindo nome e CRM
     * Método previsto no diagrama de classes da atividade, mas sem uso nesta primeira versão
     */
    public String dados(){
        return getNome() + " - CRM: " + crm;
    }

    /**
     * @return descrição textual de todas as consultas realizadas pelo médico.
     * Método previsto no diagrama de classes da atividade, mas sem uso nesta primeira versão
     * A verificação considera tanto a lista nula quanto vazia, pois um médico recuperado
     * do banco sem consultas apresenta uma lista vazia, e não uma referência nula
     */
    public String consultas(){
        if(consultas == null || consultas.isEmpty())
            return "O médico " + getNome() + " não possui consultas cadastradas";

        StringBuilder sb = new StringBuilder();
        for(Consulta c : consultas)
            sb.append(c.dados()).append("\n");

        return sb.toString();
    }

    public String getCrm() {
        return crm;
    }

    public void setCrm(String crm) {
        this.crm = crm;
    }

    public Double getValorConsulta() {
        return valorConsulta;
    }

    public void setValorConsulta(Double valorConsulta) {
        this.valorConsulta = valorConsulta;
    }

    public Integer getDuracaoConsulta() {
        return duracaoConsulta;
    }

    public void setDuracaoConsulta(Integer duracaoConsulta) {
        this.duracaoConsulta = duracaoConsulta;
    }

    public List<Consulta> getConsultas() {
        return consultas;
    }

    public void setConsultas(List<Consulta> consultas) {
        this.consultas = consultas;
    }

    public List<Agenda> getAgendas() {
        return agendas;
    }

    public void setAgendas(List<Agenda> agendas) {
        this.agendas = agendas;
    }
}
