package br.edu.ifto.clinica.model.repository;

import br.edu.ifto.clinica.model.entity.Secretario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Interface de repositório responsável pelas operações de acesso aos dados da entidade Secretario.
 * Ao estender JpaRepository, o Spring Data JPA cria automaticamente a implementação concreta
 * desta interface em tempo de execução, disponibilizando métodos prontos para operações CRUD.
 * Os parâmetros genéricos <Secretario, Long> indicam a entidade gerenciada e o tipo da sua chave primária.
 *
 * @Repository indica ao Spring que esta interface pertence à camada de persistência (acesso aos dados)
 */
@Repository
public interface SecretarioRepository extends JpaRepository<Secretario, Long> {
}
