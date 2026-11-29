package br.edu.ifto.clinica.model.repository;

import br.edu.ifto.clinica.model.entity.Perfil;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Interface de repositório responsável pelas operações de acesso aos dados da entidade Perfil.
 * Ao estender JpaRepository, o Spring Data JPA cria automaticamente a implementação concreta
 * desta interface em tempo de execução, disponibilizando métodos prontos para operações CRUD.
 * Os parâmetros genéricos <Perfil, Long> indicam a entidade gerenciada e o tipo da sua chave primária.
 *
 * @Repository indica ao Spring que esta interface pertence à camada de persistência (acesso aos dados)
 */
@Repository
public interface PerfilRepository extends JpaRepository<Perfil, Long> {
    /**
     * Busca pelo nome do método. Retorna o perfil com o nome informado (ex.: "MEDICO"), ou null
     */
    Perfil findByNome(String nome);
}
