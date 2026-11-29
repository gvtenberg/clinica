package br.edu.ifto.clinica.model.entity;

import jakarta.persistence.*;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Entidade que representa o paciente, conforme o diagrama de classes da atividade
 *
 * @Entity indica ao JPA que a classe deve ser mapeada para uma tabela do banco de dados
 * @Table define o nome da tabela correspondente
 */
@Entity
public class Paciente extends PessoaFisica implements Serializable {

    /**
     * Agendamentos deste paciente, inclusive os cancelados (histórico)
     */
    @OneToMany(mappedBy = "paciente")
    private List<Agendamento> agendamentos;

    public Paciente() {}

    /**
     * @return descrição textual do paciente, reunindo nome e telefone
     * Método previsto no diagrama de classes da atividade, mas sem uso nesta primeira versão
     */
    public String dados(){
        return getNome() + " - " + getTelefone();
    }

    /**
     * @return descrição textual de todas as consultas do paciente.
     * Método previsto no diagrama de classes da atividade, mas sem uso nesta primeira versão
     * getConsultas() nunca devolve null: sem consultas, devolve uma lista vazia
     */
    public String consultas(){
        List<Consulta> consultas = getConsultas();
        if(consultas.isEmpty())
            return "O paciente " + getNome() + " não possui consultas cadastradas";

        StringBuilder sb = new StringBuilder();
        for(Consulta c : consultas)
            sb.append(c.dados()).append("\n");

        return sb.toString();
    }

    /**
     * A consulta não guarda mais o paciente: ela é ligada ao agendamento (Atividade 9).
     * Por isso a lista é montada a partir dos agendamentos que já viraram consulta
     * @return consultas do paciente (lista vazia se não houver)
     */
    public List<Consulta> getConsultas() {
        List<Consulta> consultas = new ArrayList<>();
        if(agendamentos != null)
            for(Agendamento a : agendamentos)
                if(a.getConsulta() != null)
                    consultas.add(a.getConsulta());
        return consultas;
    }

    public List<Agendamento> getAgendamentos() {
        return agendamentos;
    }

    public void setAgendamentos(List<Agendamento> agendamentos) {
        this.agendamentos = agendamentos;
    }
}
