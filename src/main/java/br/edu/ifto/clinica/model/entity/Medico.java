package br.edu.ifto.clinica.model.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.io.Serializable;
import java.util.ArrayList;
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
     * getConsultas() nunca devolve null: sem consultas, devolve uma lista vazia
     */
    public String consultas(){
        List<Consulta> consultas = getConsultas();
        if(consultas.isEmpty())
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

    /**
     * A consulta não guarda mais o médico: ela é ligada ao agendamento, que é ligado ao horário do médico (Atividade 9).
     * Por isso a lista é montada percorrendo os horários e os agendamentos que já viraram consulta
     * @return consultas do médico (lista vazia se não houver)
     */
    public List<Consulta> getConsultas() {
        List<Consulta> consultas = new ArrayList<>();
        if(agendas != null)
            for(Agenda horario : agendas)
                for(Agendamento a : horario.getAgendamentos())
                    if(a.getConsulta() != null)
                        consultas.add(a.getConsulta());
        return consultas;
    }

    public List<Agenda> getAgendas() {
        return agendas;
    }

    public void setAgendas(List<Agenda> agendas) {
        this.agendas = agendas;
    }
}
