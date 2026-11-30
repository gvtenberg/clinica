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
 */
@Entity
public class Medico extends PessoaFisica implements Serializable {

    @NotBlank(message = "O CRM é obrigatório")
    private String crm;

    /**
     * Especialidades atendidas pela clínica. Cada valor guarda o texto exibido nas telas
     * (descricao), já que o nome do enum não pode ter acento nem espaço
     */
    public enum Especialidade {
        CLINICO_GERAL("Clínico geral"),
        CARDIOLOGIA("Cardiologia"),
        DERMATOLOGIA("Dermatologia"),
        GINECOLOGIA("Ginecologia"),
        ORTOPEDIA("Ortopedia"),
        PEDIATRIA("Pediatria"),
        PSIQUIATRIA("Psiquiatria");

        private final String descricao;

        Especialidade(String descricao) {
            this.descricao = descricao;
        }

        public String getDescricao() {
            return descricao;
        }
    }

    /**
     * Grava o nome da especialidade ("CARDIOLOGIA"), como a situação da Agenda
     */
    @NotNull(message = "A especialidade é obrigatória")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Especialidade especialidade;

    /**
     * Valor padrão da consulta deste médico.
     * Ao cadastrar um horário na agenda, o valor é copiado para o horário. Assim,
     * mudar o valor do médico não altera os horários já cadastrados.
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
     * Horários da agenda deste médico.
     * A chave estrangeira fica na tabela agenda
     */
    @OneToMany(mappedBy = "medico")
    private List<Agenda> agendas;

    public Medico() {}

    /**
     * @return descrição textual do médico, reunindo nome e CRM.
     * Método previsto no diagrama de classes da atividade, mas ainda sem uso no sistema
     */
    public String dados(){
        return "Dr.(a) " + getNome() + " - CRM: " + crm;
    }

    /**
     * @return descrição textual de todas as consultas realizadas pelo médico.
     * Método previsto no diagrama de classes da atividade, mas ainda sem uso no sistema
     * getConsultas() nunca devolve null. Quando não há consultas, devolve uma lista vazia
     */
    public String consultas(){
        List<Consulta> consultas = getConsultas();
        if(consultas.isEmpty())
            return "Dr.(a) " + getNome() + " não possui consultas cadastradas";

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

    public Especialidade getEspecialidade() {
        return especialidade;
    }

    public void setEspecialidade(Especialidade especialidade) {
        this.especialidade = especialidade;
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
     * Desde a Atividade 9, a consulta não guarda mais o médico. Ela é ligada ao agendamento, que é ligado
     * ao horário do médico. Por isso, a lista é montada percorrendo os horários e os agendamentos que já viraram consulta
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
