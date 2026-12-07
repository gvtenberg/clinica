package br.edu.ifto.clinica.controller;

import java.util.List;

/**
 * Divide uma lista em páginas de 10 itens (paginação em memória, suficiente para as listas da clínica).
 * A página vem da URL (?page=0, 1, 2...), como no Spring Data, mas a tela mostra 1, 2, 3...
 * Um número de página inválido ou fora do intervalo é ajustado para a primeira ou a última
 */
public class Paginacao<T> {

    public static final int TAMANHO = 10;

    private final List<T> itens;
    private final int pagina;
    private final int totalPaginas;
    private final int total;

    public Paginacao(List<T> todos, int pagina) {
        this.total = todos.size();
        this.totalPaginas = Math.max(1, (int) Math.ceil(total / (double) TAMANHO));
        this.pagina = Math.min(Math.max(pagina, 0), totalPaginas - 1);
        int inicio = this.pagina * TAMANHO;
        this.itens = todos.subList(inicio, Math.min(inicio + TAMANHO, total));
    }

    public List<T> getItens() { return itens; }
    public int getPagina() { return pagina; }
    public int getTotalPaginas() { return totalPaginas; }
    public int getTotal() { return total; }
    public int getPrimeiro() { return total == 0 ? 0 : pagina * TAMANHO + 1; }
    public int getUltimo() { return pagina * TAMANHO + itens.size(); }
}
