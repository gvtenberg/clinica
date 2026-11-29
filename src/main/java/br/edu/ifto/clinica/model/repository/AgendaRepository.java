package br.edu.ifto.clinica.model.repository;

import br.edu.ifto.clinica.model.entity.Agenda;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface AgendaRepository extends JpaRepository<Agenda, Long> {

    /**
     * Busca pelo nome do método (como o findByCpf): o Spring monta a consulta a partir de
     * "Medico Id", "Data" e "Horario". Retorna null quando o horário ainda não existe
     */
    Agenda findByMedicoIdAndDataAndHorario(Long idMedico, LocalDate data, LocalTime horario);

    /**
     * Horários de todos os médicos em uma situação, de agora em diante:
     * dias seguintes a hoje, ou hoje a partir da hora atual
     */
    @Query("select a from Agenda a where a.situacao = :situacao " +
            "and (a.data > :hoje or (a.data = :hoje and a.horario >= :agora)) " +
            "order by a.data, a.horario, a.medico.nome")
    List<Agenda> findFuturos(@Param("situacao") Agenda.Situacao situacao,
                             @Param("hoje") LocalDate hoje, @Param("agora") LocalTime agora);

    /**
     * Mesma busca da anterior, mas com os horários de um médico específico
     */
    @Query("select a from Agenda a where a.medico.id = :idMedico and a.situacao = :situacao " +
            "and (a.data > :hoje or (a.data = :hoje and a.horario >= :agora)) " +
            "order by a.data, a.horario")
    List<Agenda> findFuturosDoMedico(@Param("idMedico") Long idMedico, @Param("situacao") Agenda.Situacao situacao,
                                     @Param("hoje") LocalDate hoje, @Param("agora") LocalTime agora);
}
