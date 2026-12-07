package br.edu.ifto.clinica.model.repository;

import br.edu.ifto.clinica.model.entity.Consulta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Interface de repositório responsável pelas operações de acesso aos dados da entidade Consulta.
 * Ao estender JpaRepository, o Spring Data JPA cria automaticamente a implementação concreta
 * desta interface em tempo de execução, disponibilizando métodos prontos para operações CRUD.
 * Os parâmetros genéricos <Consulta, Long> indicam a entidade gerenciada e o tipo da sua chave primária.
 *
 * @Repository indica ao Spring que esta interface pertence à camada de persistência (acesso aos dados)
 */
@Repository
public interface ConsultaRepository extends JpaRepository<Consulta, Long> {

    /**
     * Todas as consultas, da mais antiga para a mais nova.
     * A data fica no horário da agenda, por isso a busca navega c.agendamento.agenda
     */
    @Query("select c from Consulta c order by c.agendamento.agenda.data, c.agendamento.agenda.horario")
    List<Consulta> findTodas();

    /**
     * Consultas que um médico está atendendo agora (no máximo uma por dia)
     */
    @Query("select c from Consulta c where c.emConsulta = true and c.agendamento.agenda.medico.id = :idMedico")
    List<Consulta> findEmConsulta(@Param("idMedico") Long idMedico);
}
