package br.edu.ifto.clinica.model.entity;

import jakarta.persistence.*;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Entidade que representa o paciente, conforme o diagrama de classes da atividade
 *
 * @Entity indica ao JPA que a classe deve ser mapeada para uma tabela do banco de dados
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
     * @return descrição textual do paciente, reunindo nome e telefone.
     * Método previsto no diagrama de classes da atividade, mas ainda sem uso no sistema
     */
    public String dados(){
        return getNome() + " - " + getTelefone();
    }

    /**
     * @return quantas vezes o paciente faltou (agendamentos com a situação FALTOU).
     * Usa a lista de agendamentos que o JPA já carrega, sem consulta nova no repositório
     */
    /**
     * Quando o próprio paciente aceitou os Termos de uso e a Política de Privacidade no cadastro (LGPD). Null para quem a clínica cadastrou
     */
    private java.time.LocalDateTime aceiteTermosEm;

    public java.time.LocalDateTime getAceiteTermosEm() {
        return aceiteTermosEm;
    }

    public void setAceiteTermosEm(java.time.LocalDateTime aceiteTermosEm) {
        this.aceiteTermosEm = aceiteTermosEm;
    }

    public int getFaltas() {
        int faltas = 0;
        if (agendamentos == null) // Paciente novo, vindo do formulário
            return 0;
        for (Agendamento a : agendamentos)
            if (a.getSituacao() == Agendamento.Situacao.FALTOU)
                faltas++;
        return faltas;
    }

    /**
     * @return quantas consultas o paciente já realizou. Zero significa primeira consulta
     */
    public int getConsultasRealizadas() {
        int total = 0;
        if (agendamentos == null)
            return 0;
        for (Agendamento a : agendamentos)
            if (a.getSituacao() == Agendamento.Situacao.REALIZADO)
                total++;
        return total;
    }

    /**
     * @return descrição textual de todas as consultas do paciente.
     * Método previsto no diagrama de classes da atividade, mas ainda sem uso no sistema
     * getConsultas() nunca devolve null. Quando não há consultas, devolve uma lista vazia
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
     * Desde a Atividade 9, a consulta não guarda mais o paciente, pois é ligada ao agendamento.
     * Por isso, a lista é montada a partir dos agendamentos que já viraram consulta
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
