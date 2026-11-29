package br.edu.ifto.clinica.model.repository;

import br.edu.ifto.clinica.model.entity.Agendamento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface AgendamentoRepository extends JpaRepository<Agendamento, Long> {

    /**
     * Todos os agendamentos, do horário mais próximo para o mais distante
     */
    @Query("select a from Agendamento a order by a.agenda.data, a.agenda.horario")
    List<Agendamento> findTodos();

    /**
     * Agendamentos de um paciente
     */
    @Query("select a from Agendamento a where a.paciente.id = :idPaciente order by a.agenda.data, a.agenda.horario")
    List<Agendamento> findDoPaciente(@Param("idPaciente") Long idPaciente);

    /**
     * Agendamentos nos horários de um médico (o médico fica no horário, por isso a.agenda.medico)
     */
    @Query("select a from Agendamento a where a.agenda.medico.id = :idMedico order by a.agenda.data, a.agenda.horario")
    List<Agendamento> findDoMedico(@Param("idMedico") Long idMedico);

    /**
     * Busca pelo nome do método: "AgendaData" e "AgendaHorario" navegam até a data e o horário da agenda.
     * Serve para impedir que um paciente tenha dois agendamentos na mesma data e hora (com médicos diferentes)
     */
    List<Agendamento> findByPacienteIdAndSituacaoAndAgendaDataAndAgendaHorario(Long idPaciente, Agendamento.Situacao situacao, LocalDate data, LocalTime horario);
}
