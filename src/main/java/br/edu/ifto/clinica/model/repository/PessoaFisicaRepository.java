package br.edu.ifto.clinica.model.repository;

import br.edu.ifto.clinica.model.entity.PessoaFisica;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Interface de repositório responsável pelas operações de acesso aos dados da entidade PessoaFisica.
 * Usado para procurar um CPF entre pacientes, médicos e secretários, que herdam de PessoaFisica.
 * Ao estender JpaRepository, o Spring Data JPA cria automaticamente a implementação concreta
 * desta interface em tempo de execução, disponibilizando métodos prontos para operações CRUD.
 * Os parâmetros genéricos <PessoaFisica, Long> indicam a entidade gerenciada e o tipo da sua chave primária.
 *
 * @Repository indica ao Spring que esta interface pertence à camada de persistência (acesso aos dados)
 */
@Repository
public interface PessoaFisicaRepository extends JpaRepository<PessoaFisica, Long> {
    /**
     * Busca pelo nome do método. Retorna a pessoa com o CPF informado, ou null quando o CPF não está cadastrado
     */
    PessoaFisica findByCpf(String cpf);

    /**
     * Busca pelo nome do método. IgnoreCase faz Ana@Email.com e ana@email.com serem o mesmo e-mail.
     * Usado no login por e-mail e para impedir e-mails repetidos
     */
    PessoaFisica findByEmailIgnoreCase(String email);
}
