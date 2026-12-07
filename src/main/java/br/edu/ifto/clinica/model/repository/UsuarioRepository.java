package br.edu.ifto.clinica.model.repository;

import br.edu.ifto.clinica.model.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Interface de repositório responsável pelas operações de acesso aos dados da entidade Usuario.
 * Ao estender JpaRepository, o Spring Data JPA cria automaticamente a implementação concreta
 * desta interface em tempo de execução, disponibilizando métodos prontos para operações CRUD.
 * Os parâmetros genéricos <Usuario, Long> indicam a entidade gerenciada e o tipo da sua chave primária.
 *
 * @Repository indica ao Spring que esta interface pertence à camada de persistência (acesso aos dados)
 */
@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    /**
     * Busca a conta pelo nome de usuário. Usada no login e para impedir nomes de usuário repetidos
     */
    Usuario findByUsuario(String usuario);

    /**
     * Busca a conta pelo código do link de redefinição de senha enviado por e-mail
     */
    Usuario findByTokenRedefinicao(String tokenRedefinicao);
}
