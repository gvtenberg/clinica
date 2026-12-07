package br.edu.ifto.clinica.model.entity;

import jakarta.persistence.*;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Entidade que representa o agendamento de um paciente em um horário da agenda.
 * Um horário pode ter vários agendamentos ao longo do tempo: quando um agendamento é cancelado,
 * o horário volta a ficar livre e pode ser agendado de novo, e o cancelado fica no histórico
 *
 * @Entity indica ao JPA que a classe deve ser mapeada para uma tabela do banco de dados
 */
@Entity
public class Agendamento implements Serializable {

    /**
     * Situações possíveis de um agendamento (mesmo padrão do Agenda.Situacao).
     * REALIZADO significa que a chegada do paciente foi registrada e a consulta foi criada.
     * FALTOU significa que o paciente não veio. O horário continua ocupado, porque já passou
     */
    public enum Situacao {
        AGENDADO, REALIZADO, CANCELADO, FALTOU
    }

    /**
     * @Id define o atributo como chave primária da entidade.
     * @GeneratedValue com estratégia IDENTITY delega ao banco de dados a geração do valor,
     * por meio de coluna autoincremento
     */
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
     * @ManyToOne: um paciente pode ter vários agendamentos, e cada agendamento pertence a um paciente
     */
    @ManyToOne
    @JoinColumn(name = "id_paciente", nullable = false)
    private Paciente paciente;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Situacao situacao;

    /**
     * Fica true quando o paciente confirma que vai comparecer
     */
    @Column(nullable = false)
    private boolean confirmado;

    /**
     * Preenchido só no cancelamento. O controller verifica se o motivo foi informado
     */
    @Column(length = 255)
    private String motivoCancelamento;

    /**
     * Consulta criada ao registrar a chegada (fica null enquanto o paciente não chega).
     * Com mappedBy, a chave estrangeira fica na tabela consulta, no atributo agendamento da classe Consulta
     */
    @OneToOne(mappedBy = "agendamento")
    private Consulta consulta;

    /**
     * Preenchido quando este agendamento é o retorno de uma consulta anterior (botão "Agendar retorno").
     * O retorno não é cobrado: ao registrar a chegada, a consulta do retorno fica com valor zero
     */
    @ManyToOne
    @JoinColumn(name = "id_retorno_de")
    private Consulta retornoDe;

    public Agendamento() {}

    public Consulta getRetornoDe() {
        return retornoDe;
    }

    public void setRetornoDe(Consulta retornoDe) {
        this.retornoDe = retornoDe;
    }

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

    /**
     * @return true se o horário já começou. A falta só pode ser marcada depois disso
     */
    public boolean isJaComecou() {
        return LocalDateTime.of(agenda.getData(), agenda.getHorario()).isBefore(LocalDateTime.now());
    }

    /**
     * @return true se o paciente está AGENDADO e passaram mais de 30 minutos do horário (sem chegada nem falta).
     * Os agendados dentro dessa tolerância ainda contam como "próximas" na página inicial
     */
    public boolean isAtrasado() {
        return situacao == Situacao.AGENDADO
                && LocalDateTime.of(agenda.getData(), agenda.getHorario()).plusMinutes(30).isBefore(LocalDateTime.now());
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
