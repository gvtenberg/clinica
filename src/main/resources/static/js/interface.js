/**
 * Comportamentos comuns a todas as páginas:
 * 1. As mensagens de sucesso somem sozinhas depois de 5 segundos (as de erro ficam até o usuário fechar)
 * 2. Os botões Excluir abrem a janela de confirmação do Bootstrap antes de enviar o formulário (POST)
 * 3. Depois do primeiro clique em enviar, os botões do formulário ficam desativados (evita clique duplo)
 * O objeto bootstrap vem do bootstrap.bundle.min.js, carregado antes no footer.html
 */
document.addEventListener('DOMContentLoaded', function () {
    // 1. Mensagens de sucesso
    document.querySelectorAll('.alert-success.alert-dismissible').forEach(function (alerta) {
        setTimeout(function () {
            bootstrap.Alert.getOrCreateInstance(alerta).close();
        }, 5000);
    });

    // 2. Janela de confirmação. Cada botão Excluir tem o atributo data-confirmar com a pergunta
    const janela = document.getElementById('janela-confirmacao');

    if (janela !== null) {
        const modal = bootstrap.Modal.getOrCreateInstance(janela);
        const titulo = document.getElementById('janela-confirmacao-titulo');
        const texto = document.getElementById('janela-confirmacao-texto');
        const botaoConfirmar = document.getElementById('janela-confirmacao-botao');
        let formulario = null;

        document.querySelectorAll('[data-confirmar]').forEach(function (botao) {
            botao.addEventListener('click', function (evento) {
                evento.preventDefault();      // Não envia agora, espera a confirmação
                formulario = botao.form;      // O formulário (POST) em que o botão está
                texto.textContent = botao.dataset.confirmar;

                // Título e texto do botão podem vir do botão clicado (data-confirmar-titulo e data-confirmar-botao).
                // Sem eles, a janela fica como antes, para os botões Excluir
                titulo.textContent = botao.dataset.confirmarTitulo || 'Confirmar exclusão';
                botaoConfirmar.textContent = botao.dataset.confirmarBotao || 'Excluir';
                botaoConfirmar.disabled = false;
                modal.show();
            });
        });

        botaoConfirmar.addEventListener('click', function () {
            botaoConfirmar.disabled = true;   // Evita enviar duas vezes
            formulario.submit();
        });
    }

    // 3. Clique duplo. O evento submit só acontece depois que o navegador aceitou os campos (required etc.)
    document.querySelectorAll('form').forEach(function (formulario) {
        formulario.addEventListener('submit', function () {
            formulario.querySelectorAll('[type="submit"]').forEach(function (botao) {
                botao.disabled = true;
            });
        });
    });
});

// Ao voltar pelo botão Voltar do navegador, a página pode vir da memória com os botões ainda desativados, então eles são reativados
window.addEventListener('pageshow', function () {
    document.querySelectorAll('[type="submit"]').forEach(function (botao) {
        botao.disabled = false;
    });
});