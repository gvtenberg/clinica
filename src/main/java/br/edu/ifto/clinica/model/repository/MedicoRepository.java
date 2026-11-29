package br.edu.ifto.clinica.model.repository;

import br.edu.ifto.clinica.model.entity.Consulta;
import br.edu.ifto.clinica.model.entity.Medico;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Interface de repositório responsável pelas operações de acesso aos dados da entidade Medico.
 * Ao estender JpaRepository, o Spring Data JPA cria automaticamente a implementação concreta
 * desta interface em tempo de execução, disponibilizando métodos prontos para operações CRUD.
 * Os parâmetros genéricos <Medico, Long> indicam a entidade gerenciada e o tipo da sua chave primária.
 *
 * @Repository indica ao Spring que esta interface pertence à camada de persistência (acesso aos dados)
 */
@Repository
public interface MedicoRepository extends JpaRepository<Medico, Long> {

    /**
     * Busca todas as consultas associadas a um determinado médico via JPQL.
     * A anotação @Query especifica explicitamente a instrução JPQL necessária para que o Spring Data.
     * JPA retorne objetos do tipo Consulta, navegando de c.agendamento até o médico do horário e evitando erros de
     * derivação automática de nome de método. O parâmetro nomeado :id é vinculado pela anotação @Param("id"),
     * garantindo proteção contra SQL Injection. O resultado é exibido na tela de consultas
     * do médico
     *
     * @param id identificador do médico pesquisado
     * @return lista com todas as consultas vinculadas ao médico informado
     */
    @Query("select c from Consulta c where c.agendamento.agenda.medico.id = :id order by c.agendamento.agenda.data, c.agendamento.agenda.horario")
    public List<Consulta> findConsultasById(@Param("id") Long id);

    /**
     * Busca a pessoa pelo nome de usuário da conta vinculada a ela
     */
    @Query("select medico from Medico medico where medico.usuario.usuario = :login")
    Medico findByLogin(@Param("login") String login);

    /**
     * Médicos de uma especialidade, em ordem de nome (busca pelo nome do método)
     */
    List<Medico> findByEspecialidadeOrderByNome(Medico.Especialidade especialidade);

    /**
     * Todos os médicos em ordem de nome
     */
    List<Medico> findAllByOrderByNome();
}
