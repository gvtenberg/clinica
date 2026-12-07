package br.edu.ifto.clinica.model.entity;

import jakarta.persistence.*;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Entidade que representa a consulta médica, conforme o diagrama de classes da atividade.
 * A partir da Atividade 9, a consulta nasce de um agendamento, quando a chegada do paciente é registrada.
 * Paciente, médico e data não ficam mais gravados aqui, pois são buscados pelo agendamento
 * (agendamento -> paciente; agendamento -> horário da agenda -> médico, data e horário).
 * Assim, esses dados ficam em um só lugar e nunca ficam diferentes do que foi agendado.
 *
 * @Entity indica ao JPA que a classe deve ser mapeada para uma tabela do banco de dados
 */
@Entity
public class Consulta implements Serializable {

    /**
     * @Id define o atributo como chave primária da entidade.
     * @GeneratedValue com estratégia IDENTITY delega ao banco de dados a geração do valor,
     * por meio de coluna autoincremento
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * @OneToOne: cada agendamento gera no máximo uma consulta, e cada consulta vem de um agendamento.
     * A consulta é o lado dono da relação, pois a chave estrangeira id_agendamento fica na tabela consulta
     * unique = true impede, no banco, duas consultas para o mesmo agendamento
     */
    @OneToOne(optional = false)
    @JoinColumn(name = "id_agendamento", nullable = false, unique = true)
    private Agendamento agendamento;

    /**
     * Copiado do horário da agenda ao registrar a chegada. Não é editável, então,
     * se o médico mudar o valor padrão depois, a consulta continua com o valor combinado
     */
    @Column(nullable = false)
    private Double valor;

    private String observacao;

    /**
     * false enquanto o paciente espera (chegou, mas o médico ainda não atendeu); o médico marca true ao concluir o atendimento.
     * O ColumnDefault faz as consultas inseridas sem este campo (import.sql) começarem com false
     */
    @org.hibernate.annotations.ColumnDefault("false")
    @Column(nullable = false)
    private boolean atendida;

    /**
     * true enquanto o médico está atendendo este paciente (um por médico). O paciente chega (false), é chamado (true) e depois é atendido (atendida = true)
     */
    @org.hibernate.annotations.ColumnDefault("false")
    @Column(nullable = false)
    private boolean emConsulta;

    /**
     * Agendamentos marcados como retorno desta consulta (os cancelados também ficam na lista)
     */
    @OneToMany(mappedBy = "retornoDe")
    private java.util.List<Agendamento> retornos;

    public Consulta() {}

    public boolean isEmConsulta() {
        return emConsulta;
    }

    public void setEmConsulta(boolean emConsulta) {
        this.emConsulta = emConsulta;
    }

    public boolean isAtendida() {
        return atendida;
    }

    public void setAtendida(boolean atendida) {
        this.atendida = atendida;
    }

    /**
     * @return o agendamento de retorno que ainda vale (não cancelado), ou null se nenhum foi marcado
     */
    public Agendamento getRetornoAgendado() {
        if(retornos == null)
            return null;
        for(Agendamento a : retornos)
            if(a.getSituacao() != Agendamento.Situacao.CANCELADO)
                return a;
        return null;
    }

    /**
     * @return último dia para marcar o retorno: 30 dias depois da consulta
     */
    public java.time.LocalDate getPrazoRetorno() {
        return getData().toLocalDate().plusDays(30);
    }

    /**
     * @return true se ainda dá para marcar o retorno: a consulta não é um retorno, está no prazo
     * de 30 dias e não tem retorno marcado
     */
    public boolean isRetornoDisponivel() {
        return agendamento.getRetornoDe() == null && getRetornoAgendado() == null
                && !java.time.LocalDate.now().isAfter(getPrazoRetorno());
    }

    /**
     * @return true se a consulta pode ter retorno, mas o prazo de 30 dias já acabou sem retorno marcado
     */
    public boolean isPrazoRetornoEncerrado() {
        return agendamento.getRetornoDe() == null && getRetornoAgendado() == null
                && java.time.LocalDate.now().isAfter(getPrazoRetorno());
    }

    /**
     * @return descrição textual da consulta, reunindo paciente, data, médico, valor e observação.
     * Método previsto no diagrama de classes da atividade, mas ainda sem uso no sistema
     */
    public String dados(){
        return getPaciente().getNome() + " | " + getData().toString() + " | Dr.(a) " + getMedico().getNome() + " | R$ " +  valor + " | Obs.: " + observacao;
    }

    /**
     * @return paciente do agendamento. As telas continuam usando c.paciente, como antes
     */
    public Paciente getPaciente() {
        return agendamento.getPaciente();
    }

    /**
     * @return médico do horário da agenda. As telas continuam usando c.medico, como antes
     */
    public Medico getMedico() {
        return agendamento.getAgenda().getMedico();
    }

    /**
     * @return data e horário juntos, montados a partir do horário da agenda. As telas continuam usando c.data
     */
    public LocalDateTime getData() {
        return LocalDateTime.of(agendamento.getAgenda().getData(), agendamento.getAgenda().getHorario());
    }

    /**
     * @return data no formato 25/ago/2026, pelo horário da agenda (mesmo formato das outras telas)
     */
    public String getDataFormatada() {
        return agendamento.getAgenda().getDataFormatada();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Agendamento getAgendamento() {
        return agendamento;
    }

    public void setAgendamento(Agendamento agendamento) {
        this.agendamento = agendamento;
    }

    public Double getValor() {
        return valor;
    }

    public void setValor(Double valor) {
        this.valor = valor;
    }

    public String getObservacao() {
        return observacao;
    }

    public void setObservacao(String observacao) {
        this.observacao = observacao;
    }
}
