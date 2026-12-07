package br.edu.ifto.clinica.model.repository;

import br.edu.ifto.clinica.model.entity.Agendamento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Interface de repositório responsável pelas operações de acesso aos dados da entidade Agendamento.
 * Ao estender JpaRepository, o Spring Data JPA cria automaticamente a implementação concreta
 * desta interface em tempo de execução, disponibilizando métodos prontos para operações CRUD.
 * Os parâmetros genéricos <Agendamento, Long> indicam a entidade gerenciada e o tipo da sua chave primária
 */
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
     * Busca pelo nome do método. "AgendaData" e "AgendaHorario" navegam até a data e o horário da agenda.
     * Serve para impedir que um paciente tenha dois agendamentos na mesma data e hora (com médicos diferentes)
     */
    List<Agendamento> findByPacienteIdAndSituacaoAndAgendaDataAndAgendaHorario(Long idPaciente, Agendamento.Situacao situacao, LocalDate data, LocalTime horario);

    /**
     * Página inicial do secretário e do administrador. Traz os agendamentos do dia, menos os cancelados.
     * "SituacaoNot" quer dizer "situação diferente de"
     */
    List<Agendamento> findByAgendaDataAndSituacaoNotOrderByAgendaHorario(LocalDate data, Agendamento.Situacao situacao);

    /**
     * Página inicial do médico. Traz os agendamentos do dia nos seus horários, menos os cancelados
     */
    List<Agendamento> findByAgendaMedicoIdAndAgendaDataAndSituacaoNotOrderByAgendaHorario(Long idMedico, LocalDate data, Agendamento.Situacao situacao);

    /**
     * Página inicial do paciente. Traz os seus próximos agendamentos (de hoje em diante) com a situação informada.
     * "GreaterThanEqual" quer dizer "maior ou igual a"
     */
    List<Agendamento> findByPacienteIdAndSituacaoAndAgendaDataGreaterThanEqualOrderByAgendaDataAscAgendaHorarioAsc(Long idPaciente, Agendamento.Situacao situacao, LocalDate data);

    /**
     * Busca pelo nome do método. Retorna true quando o paciente tem pelo menos um agendamento nos horários do médico.
     * Serve para o médico abrir só a página dos seus pacientes
     */
    boolean existsByPacienteIdAndAgendaMedicoId(Long idPaciente, Long idMedico);

    /**
     * Todos os agendamentos de um paciente, do mais antigo ao mais novo, para a coluna Situação da página do paciente
     */
    List<Agendamento> findByPacienteIdOrderByAgendaDataAscAgendaHorarioAsc(Long idPaciente);

    /**
     * Agenda do dia com os cancelados também (cartão "Todos" e "Cancelados" da página inicial)
     */
    List<Agendamento> findByAgendaDataOrderByAgendaHorario(LocalDate data);

    List<Agendamento> findByAgendaMedicoIdAndAgendaDataOrderByAgendaHorario(Long idMedico, LocalDate data);
}
