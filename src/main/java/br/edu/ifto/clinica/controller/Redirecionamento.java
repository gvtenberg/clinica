package br.edu.ifto.clinica.controller;

import java.net.URI;
import java.net.URISyntaxException;

/**
 * Ajuda os controllers a voltar para a página de onde veio o clique, mantendo os filtros da página inicial.
 * O destino é sempre uma página do próprio sistema: só o caminho "/" e a sua query são reaproveitados
 */
public final class Redirecionamento {

    private Redirecionamento() {}

    /**
     * @param referer cabeçalho Referer da requisição (pode ser null)
     * @param padrao  destino quando o clique não veio da página inicial nem da lista de agendamentos
     * @return o redirect para a página inicial (com os filtros), para a lista de agendamentos ou o padrão
     */
    public static String voltar(String referer, String padrao) {
        if(referer != null) {
            try {
                URI uri = new URI(referer);
                String caminho = uri.getPath();
                if(caminho == null || caminho.isEmpty() || caminho.equals("/")) {
                    String query = uri.getRawQuery();
                    return "redirect:/" + (query != null ? "?" + query : "");
                }
                if(caminho.startsWith("/agendamentos"))
                    return "redirect:/agendamentos/list";
            } catch(URISyntaxException e) {
                // Referer inválido: usa o destino padrão
            }
        }
        return padrao;
    }

    /**
     * Como voltar(), mas quem clicou na própria tela da consulta (/consultas/edit/N) continua nela
     */
    public static String voltarComConsulta(String referer, String padrao) {
        if(referer != null) {
            try {
                String caminho = new URI(referer).getPath();
                if(caminho != null && caminho.matches("/consultas/edit/\\d+"))
                    return "redirect:" + caminho;
            } catch(URISyntaxException e) {
                // Referer inválido: segue para o voltar normal
            }
        }
        return voltar(referer, padrao);
    }
}
