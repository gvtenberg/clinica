package br.edu.ifto.clinica.model.entity;

import jakarta.persistence.*;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Entidade que representa o agendamento de um paciente em um horário da agenda.
 * Um horário pode ter vários agendamentos ao longo do tempo: quando um agendamento é cancelado,
 * o horário volta a ficar livre e pode ser agendado de novo, e o cancelado fica no histórico
 */
@Entity
public class Agendamento implements Serializable {

    /**
     * Situações possíveis de um agendamento (mesmo padrão do Agenda.Situacao).
     * REALIZADO: a chegada do paciente foi registrada e a consulta foi criada
     */
    public enum Situacao {
        AGENDADO, REALIZADO, CANCELADO
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * @ManyToOne: um horário pode ter vários agendamentos (os cancelados ficam no histórico)
     */
    @ManyToOne
    @JoinColumn(name = "id_agenda", nullable = false)
    private Agenda agenda;

    /**
     * @ManyToOne: um horário pode ter vários agendamentos (os cancelados ficam no histórico)
     */
    @ManyToOne
    @JoinColumn(name = "id_paciente", nullable = false)
    private Paciente paciente;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Situacao situacao;

    /**
     * true quando o paciente confirmou que vai comparecer
     */
    @Column(nullable = false)
    private boolean confirmado;

    /**
     * Preenchido só no cancelamento; o controller verifica se foi informado
     */
    @Column(length = 255)
    private String motivoCancelamento;

    /**
     * Consulta criada ao registrar a chegada (null enquanto não chegou).
     * mappedBy: a chave estrangeira fica na tabela consulta, no atributo agendamento da classe Consulta
     */
    @OneToOne(mappedBy = "agendamento")
    private Consulta consulta;

    public Agendamento() {}

    /**
     * @return true se faltam mais de 24 horas para o horário.
     * O paciente só pode confirmar ou cancelar dentro desse prazo
     */
    public boolean faltamMaisDe24h() {
        LocalDateTime inicio = LocalDateTime.of(agenda.getData(), agenda.getHorario());
        return LocalDateTime.now().plusHours(24).isBefore(inicio);
    }

    /**
     * @return true se o horário é hoje. A chegada só pode ser registrada no dia
     */
    public boolean isHoje() {
        return agenda.getData().equals(LocalDate.now());
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Agenda getAgenda() {
        return agenda;
    }

    public void setAgenda(Agenda agenda) {
        this.agenda = agenda;
    }

    public Paciente getPaciente() {
        return paciente;
    }

    public void setPaciente(Paciente paciente) {
        this.paciente = paciente;
    }

    public Situacao getSituacao() {
        return situacao;
    }

    public void setSituacao(Situacao situacao) {
        this.situacao = situacao;
    }

    public boolean isConfirmado() {
        return confirmado;
    }

    public void setConfirmado(boolean confirmado) {
        this.confirmado = confirmado;
    }

    public String getMotivoCancelamento() {
        return motivoCancelamento;
    }

    public void setMotivoCancelamento(String motivoCancelamento) {
        this.motivoCancelamento = motivoCancelamento;
    }

    public Consulta getConsulta() {
        return consulta;
    }

    public void setConsulta(Consulta consulta) {
        this.consulta = consulta;
    }
}
