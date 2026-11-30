package br.edu.ifto.clinica.model.repository;

import br.edu.ifto.clinica.model.entity.Agenda;
import br.edu.ifto.clinica.model.entity.Medico;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Interface de repositório responsável pelas operações de acesso aos dados da entidade Agenda.
 * Ao estender JpaRepository, o Spring Data JPA cria automaticamente a implementação concreta
 * desta interface em tempo de execução, disponibilizando métodos prontos para operações CRUD.
 * Os parâmetros genéricos <Agenda, Long> indicam a entidade gerenciada e o tipo da sua chave primária
 */
public interface AgendaRepository extends JpaRepository<Agenda, Long> {

    /**
     * Busca pelo nome do método, como o findByCpf. O Spring monta a consulta a partir de
     * "Medico Id", "Data" e "Horario". Retorna null quando o horário ainda não existe
     */
    Agenda findByMedicoIdAndDataAndHorario(Long idMedico, LocalDate data, LocalTime horario);

    /**
     * Horários livres de um período (o mês do calendário), de agora em diante.
     * Os filtros de médico e de especialidade são opcionais: quando o parâmetro chega nulo,
     * a condição "is null" é verdadeira e o filtro deixa de valer
     */
    @Query("select a from Agenda a where a.situacao = :situacao " +
            "and (:idMedico is null or a.medico.id = :idMedico) " +
            "and (:especialidade is null or a.medico.especialidade = :especialidade) " +
            "and a.data between :inicio and :fim " +
            "and (a.data > :hoje or (a.data = :hoje and a.horario >= :agora)) " +
            "order by a.data, a.medico.nome, a.horario")
    List<Agenda> findLivresDoPeriodo(@Param("situacao") Agenda.Situacao situacao,
                                     @Param("idMedico") Long idMedico,
                                     @Param("especialidade") Medico.Especialidade especialidade,
                                     @Param("inicio") LocalDate inicio, @Param("fim") LocalDate fim,
                                     @Param("hoje") LocalDate hoje, @Param("agora") LocalTime agora);

    /**
     * Horários de um período em uma situação, inclusive os que já passaram.
     * Usada para mostrar os horários agendados no calendário da equipe (médico, secretário e administrador)
     */
    @Query("select a from Agenda a where a.situacao = :situacao " +
            "and (:idMedico is null or a.medico.id = :idMedico) " +
            "and (:especialidade is null or a.medico.especialidade = :especialidade) " +
            "and a.data between :inicio and :fim " +
            "order by a.data, a.horario")
    List<Agenda> findDoPeriodo(@Param("situacao") Agenda.Situacao situacao,
                               @Param("idMedico") Long idMedico,
                               @Param("especialidade") Medico.Especialidade especialidade,
                               @Param("inicio") LocalDate inicio, @Param("fim") LocalDate fim);
}
