package br.edu.ifto.clinica.controller;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Divide uma lista em páginas (paginação em memória, suficiente para as listas da clínica).
 * A página vem da URL (?page=0, 1, 2...), como no Spring Data, mas a tela mostra 1, 2, 3...
 * O tamanho da página (?tam=) só aceita 10, 25, 50 ou 100. Um número de página inválido é ajustado
 * para a primeira ou a última. Os filtros da tela ficam em "filtros", para os links da navegação os manterem
 */
public class Paginacao<T> {

    public static final List<Integer> TAMANHOS = List.of(10, 25, 50, 100);

    private final List<T> itens;
    private final int pagina;
    private final int tamanho;
    private final int totalPaginas;
    private final int total;
    private String filtros = "";

    public Paginacao(List<T> todos, int pagina, Integer tam, int padrao) {
        this.tamanho = (tam != null && TAMANHOS.contains(tam)) ? tam : padrao;
        this.total = todos.size();
        this.totalPaginas = Math.max(1, (int) Math.ceil(total / (double) tamanho));
        this.pagina = Math.min(Math.max(pagina, 0), totalPaginas - 1);
        int inicio = this.pagina * tamanho;
        this.itens = todos.subList(inicio, Math.min(inicio + tamanho, total));
    }

    /**
     * Guarda os filtros atuais como parte de uma URL ("nome=valor&"), pulando os vazios.
     * Recebe pares nome, valor, nome, valor... e codifica os valores para irem com segurança no link
     */
    public Paginacao<T> comFiltros(Object... pares) {
        StringBuilder sb = new StringBuilder();
        for(int i = 0; i + 1 < pares.length; i += 2) {
            Object valor = pares[i + 1];
            if(valor != null && !valor.toString().isBlank())
                sb.append(pares[i]).append('=').append(URLEncoder.encode(valor.toString(), StandardCharsets.UTF_8)).append('&');
        }
        this.filtros = sb.toString();
        return this;
    }

    public List<T> getItens() { return itens; }
    public int getPagina() { return pagina; }
    public int getTamanho() { return tamanho; }
    public int getTotalPaginas() { return totalPaginas; }
    public int getTotal() { return total; }
    public int getPrimeiro() { return total == 0 ? 0 : pagina * tamanho + 1; }
    public int getUltimo() { return pagina * tamanho + itens.size(); }
    public List<Integer> getTamanhos() { return TAMANHOS; }

    /** Filtros mais o tamanho, para os links de página (acrescenta-se page=N no fim) */
    public String getBase() { return filtros + "tam=" + tamanho + "&"; }

    /** Só os filtros, para os links que trocam o tamanho da página */
    public String getBaseSemTam() { return filtros; }
}
