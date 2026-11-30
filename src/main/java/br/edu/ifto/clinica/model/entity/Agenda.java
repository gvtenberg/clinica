package br.edu.ifto.clinica.model.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.hibernate.annotations.ColumnDefault;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Entidade que representa um horário da agenda de um médico.
 *
 * @UniqueConstraint impede, no próprio banco, dois horários iguais (mesmo médico, data e horário).
 * O controller também faz essa verificação antes de salvar, para mostrar uma mensagem amigável.
 * A restrição do banco é a última barreira, caso duas pessoas cadastrem o mesmo horário ao mesmo tempo
 *
 * @Entity indica ao JPA que a classe deve ser mapeada para uma tabela do banco de dados
 */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"id_medico", "data", "horario"}))
public class Agenda implements Serializable {

    /**
     * Situações possíveis de um horário.
     * Um enum é uma lista fixa de valores. O compilador só aceita os valores escritos aqui,
     * o que evita os erros de digitação que poderiam ocorrer em um campo de texto.
     * Fica dentro da Agenda porque só faz sentido para o horário. Nas outras classes, usa-se Agenda.Situacao
     */
    public enum Situacao{
        DISPONIVEL,
        AGENDADO
    }

    /**
     * Agendamentos deste horário, inclusive os cancelados (histórico)
     */
    @OneToMany(mappedBy = "agenda")
    private List<Agendamento> agendamentos;

    /**
     * @Id define o atributo como chave primária da entidade.
     * @GeneratedValue com estratégia IDENTITY delega ao banco de dados a geração do valor,
     * por meio de coluna autoincremento
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * @ManyToOne: um médico possui vários horários, e cada horário pertence a um médico.
     * O médico é definido no controller (o médico logado ou o escolhido pelo secretário),
     * por isso não há @NotNull aqui. A verificação é feita no controller
     */
    @ManyToOne
    @JoinColumn(name = "id_medico", nullable = false)
    private Medico medico;

    /**
     * @DateTimeFormat informa ao Spring o formato enviado pelo campo date do formulário.
     * O atributo nullable definido como false torna a coluna obrigatória no banco (NOT NULL)
     */
    @NotNull(message = "A data é obrigatória")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @Column(nullable = false)
    private LocalDate data;

    /**
     * O campo time do formulário envia a hora no formato 08:30
     */
    @NotNull(message = "O horário é obrigatório")
    @DateTimeFormat(pattern = "HH:mm")
    @Column(nullable = false)
    private LocalTime horario;

     /**
     * Cópia do valor padrão do médico, que pode ser alterada só neste horário.
     * Não tem @NotNull porque, se o campo ficar vazio, o controller usa o valor padrão do médico.
     * @Positive só é verificado quando há valor (nulo é aceito)
     */
     @Positive(message = "O valor da consulta deve ser maior que zero")
     @Column(nullable = false)
     private Double valor;

     /**
     * Cópia da duração do médico, em minutos, feita pelo controller ao salvar
     */
     @Column(nullable = false)
     private Integer duracao;

     /**
     * @Enumerated(EnumType.STRING) grava o nome da situação ("DISPONIVEL").
     * Sem ela, o JPA gravaria a posição na lista (0, 1), e mudar a ordem do enum
     * trocaria a situação de todos os horários já gravados
     */
     @Enumerated(EnumType.STRING)
     @Column(nullable = false)
     private Situacao situacao;

    /**
     * @Version faz o controle de concorrência otimista: a cada alteração do horário, o JPA soma 1 na versão
     * e grava com "UPDATE ... WHERE id = ? AND versao = ?". Se duas pessoas agendam o mesmo horário ao mesmo tempo,
     * a primeira muda a versão e a gravação da segunda não encontra mais a versão que leu: o JPA lança
     * ObjectOptimisticLockingFailureException e o @Transactional desfaz tudo (tratado no AgendamentoController).
     * @ColumnDefault("0") cria a coluna com valor 0 para os horários inseridos pelo import.sql
     */
    @Version
    @ColumnDefault("0")
    @Column(nullable = false)
    private Integer versao;

     public Agenda() {}

    /**
     * Formato das datas nas telas (25/ago/2026). O Locale pt-BR escreve o mês em português
     */
    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MMM/yyyy", new Locale("pt", "BR"));

    /**
     * @return a data no formato 25/ago/2026. O Java escreve "ago." com ponto, e o replace retira o ponto.
     * Todas as telas que mostram data usam este método, então o formato é definido em um só lugar
     */
    public String getDataFormatada() {
        return FORMATO_DATA.format(data).replace(".", "");
    }

    public LocalTime getHorarioFim() {
         return horario.plusMinutes(duracao);
    }

    public Long getId() {
         return id;
    }

    public void setId(Long id) {
         this.id = id;
    }

    public Medico getMedico() {
         return medico;
    }

    public void setMedico(Medico medico) {
         this.medico = medico;
    }

    public LocalDate getData() {
        return data;
    }

    public void setData(LocalDate data) {
        this.data = data;
    }

    public LocalTime getHorario() {
        return horario;
    }

    public void setHorario(LocalTime horario) {
        this.horario = horario;
    }

    public Situacao getSituacao() {
        return situacao;
    }

    public void setSituacao(Situacao situacao) {
        this.situacao = situacao;
    }

    public Integer getDuracao() {
        return duracao;
    }

    public void setDuracao(Integer duracao) {
        this.duracao = duracao;
    }

    public Double getValor() {
        return valor;
    }

    public void setValor(Double valor) {
        this.valor = valor;
    }

    public List<Agendamento> getAgendamentos() {
        return agendamentos;
    }

    public void setAgendamentos(List<Agendamento> agendamentos) {
        this.agendamentos = agendamentos;
    }
}
