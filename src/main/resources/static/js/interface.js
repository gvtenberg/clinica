/**
 * Comportamentos comuns a todas as páginas:
 * 1. As mensagens de sucesso somem sozinhas depois de 5 segundos (as de erro ficam até o usuário fechar)
 * 2. Os botões Excluir abrem a janela de confirmação do Bootstrap antes de enviar o formulário (POST)
 * 3. Depois do primeiro clique em enviar, os botões do formulário ficam desativados (evita clique duplo)
 * O objeto bootstrap vem do bootstrap.bundle.min.js, carregado antes no footer.html
 */
document.addEventListener('DOMContentLoaded', function () {
    // 1. Mensagens de sucesso
    // (a mensagem com um link ou botão de ação, como "Desfazer", fica até o usuário fechar)
    document.querySelectorAll('.alert-success.alert-dismissible').forEach(function (alerta) {
        if (alerta.querySelector('a, form') !== null) return;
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

    // 4. Filtros que enviam sozinhos (form com data-auto-envio): selects e datas ao mudar, a busca depois de uma pausa na digitação
    document.querySelectorAll('form[data-auto-envio]').forEach(function (formulario) {
        let pausa;
        formulario.querySelectorAll('select, input[type="date"]').forEach(function (campo) {
            campo.addEventListener('change', function () { formulario.submit(); });
        });
        formulario.querySelectorAll('input[type="search"]').forEach(function (campo) {
            campo.addEventListener('input', function () {
                clearTimeout(pausa);
                pausa = setTimeout(function () { formulario.submit(); }, 500);
            });
            // Depois de recarregar com a busca preenchida, o cursor volta para o fim do campo
            if (campo.value !== '') {
                campo.focus();
                campo.setSelectionRange(campo.value.length, campo.value.length);
            }
        });
    });

    // 5. O atalho "/" leva o cursor para a busca de paciente (se a página tiver uma)
    document.addEventListener('keydown', function (evento) {
        const busca = document.getElementById('busca-paciente');
        const alvo = evento.target.tagName;
        if (evento.key === '/' && busca !== null && alvo !== 'INPUT' && alvo !== 'TEXTAREA' && alvo !== 'SELECT') {
            evento.preventDefault();
            busca.focus();
        }
    });

    // 6. Formulários com data-foco: o cursor já começa no primeiro campo (o Enter envia, como em qualquer formulário)
    const primeiro = document.querySelector('form[data-foco] input:not([type="hidden"]):not([readonly]):not([type="checkbox"]), form[data-foco] select');
    if (primeiro !== null && document.activeElement === document.body)
        primeiro.focus();

    // 8. Página aberta dentro de uma janela (iframe, como o cadastro rápido de paciente): esconde o menu e o rodapé,
    // e, quando o cadastro termina (a página muda para a lista de pacientes), avisa a página de fora para recarregar
    if (window.self !== window.top) {
        document.body.classList.add('embutido');
        const novo = document.getElementById('novo-paciente'); // A lista de pacientes traz o id do paciente recém-cadastrado
        if (window.location.pathname === '/pacientes/list' && novo !== null)
            window.parent.postMessage({ tipo: 'paciente-cadastrado', id: novo.dataset.id }, window.location.origin);
    }
    window.addEventListener('message', function (evento) {
        if (evento.origin === window.location.origin && evento.data && evento.data.tipo === 'paciente-cadastrado') {
            // Recarrega a página de fora já com o novo paciente escolhido (?paciente=id)
            const endereco = new URL(window.location.href);
            endereco.searchParams.set('paciente', evento.data.id);
            window.location.href = endereco.toString();
        }
    });

    // 9. Listas longas de avisos ou linhas: o elemento com data-recolhivel="N" mostra só os N primeiros filhos,
    // e o link "Mostrar mais" / "Mostrar menos" mostra ou esconde o restante
    document.querySelectorAll('[data-recolhivel]').forEach(function (container) {
        const limite = parseInt(container.dataset.recolhivel, 10);
        const itens = Array.from(container.children);
        if (itens.length <= limite) return;

        const extras = itens.slice(limite);
        let aberto = false;
        const link = document.createElement('button');
        link.type = 'button';
        link.className = 'btn btn-link btn-sm p-0 mb-3';

        function atualiza() {
            extras.forEach(function (item) { item.classList.toggle('d-none', !aberto); });
            link.textContent = aberto ? 'Mostrar menos' : 'Mostrar mais (' + extras.length + ')';
            link.setAttribute('aria-expanded', aberto);
        }
        link.addEventListener('click', function () { aberto = !aberto; atualiza(); });
        (container.tagName === 'TBODY' ? container.closest('table') : container).insertAdjacentElement('afterend', link);
        atualiza();
    });

    // 11. Agenda do dia: rola a página até o próximo paciente (linha com data-proximo), para ele ficar no meio da tela
    const proximo = document.querySelector('tr[data-proximo="sim"]');
    if (proximo !== null && document.querySelector('main .alert') === null) { // Com uma mensagem no topo, não rola (a mensagem ficaria escondida)
        const topo = proximo.getBoundingClientRect().top;
        if (topo > window.innerHeight * 0.7 || topo < 0)
            proximo.scrollIntoView({ block: 'center' });
    }

    // 12. Gerar horários: ao escolher o médico, duração e valor recebem os padrões dele (podem ser mudados depois);
    // o botão "Limpar datas e horários" esvazia só datas, dias e horários
    const formGerar = document.querySelector('form[action$="/agenda/gerar"]');
    if (formGerar !== null) {
        const selectMedico = document.getElementById('medico');
        function padroesDoMedico() {
            const opcao = selectMedico.options[selectMedico.selectedIndex];
            if (!opcao || !opcao.dataset.duracao) return;
            document.getElementById('duracaoConsulta').value = opcao.dataset.duracao;
            document.getElementById('valor').value = opcao.dataset.valor;
            formGerar.dispatchEvent(new Event('change'));
        }
        if (selectMedico !== null) {
            selectMedico.addEventListener('change', padroesDoMedico);
            if (document.getElementById('valor').value === '') padroesDoMedico();
        }
        document.getElementById('limpar-horarios').addEventListener('click', function () {
            ['dataInicio', 'dataFim', 'horaInicio', 'horaFim', 'horaInicio2', 'horaFim2'].forEach(function (id) {
                document.getElementById(id).value = '';
            });
            formGerar.querySelectorAll('input[name="dias"]').forEach(function (caixa) { caixa.checked = false; });
            formGerar.dispatchEvent(new Event('change'));
        });
    }

    // 10. Atalhos do formulário "Gerar horários": data-dias marca os dias da semana e data-periodo preenche De e Até
    document.querySelectorAll('[data-dias]').forEach(function (botao) {
        botao.addEventListener('click', function () {
            const dias = botao.dataset.dias === '' ? [] : botao.dataset.dias.split(',');
            document.querySelectorAll('input[name="dias"]').forEach(function (caixa) {
                caixa.checked = dias.includes(caixa.value);
            });
            document.querySelector('form[action$="/agenda/gerar"]').dispatchEvent(new Event('change')); // Atualiza a prévia
        });
    });
    document.querySelectorAll('[data-periodo]').forEach(function (botao) {
        botao.addEventListener('click', function () {
            const hoje = new Date();
            let de = new Date(hoje), ate;
            if (botao.dataset.periodo === 'semanas4') {
                ate = new Date(hoje); ate.setDate(ate.getDate() + 27);
            } else if (botao.dataset.periodo === 'mes') {
                ate = new Date(hoje.getFullYear(), hoje.getMonth() + 1, 0);
            } else {
                de = new Date(hoje.getFullYear(), hoje.getMonth() + 1, 1);
                ate = new Date(hoje.getFullYear(), hoje.getMonth() + 2, 0);
            }
            const iso = d => d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0');
            document.getElementById('dataInicio').value = iso(de);
            document.getElementById('dataFim').value = iso(ate);
            document.querySelector('form[action$="/agenda/gerar"]').dispatchEvent(new Event('change'));
        });
    });

    // 7. Busca dentro de uma lista (select): o campo com data-filtra-lista="id-do-select" esconde as opções que não
    // contêm o texto (nome ou CPF, com ou sem pontos). Se sobrar só uma, ela já fica escolhida
    document.querySelectorAll('[data-filtra-lista]').forEach(function (campo) {
        const lista = document.getElementById(campo.dataset.filtraLista);
        campo.addEventListener('input', function () {
            const texto = campo.value.toLowerCase().trim();
            const numeros = texto.replace(/\D/g, '');
            let visiveis = [];
            Array.from(lista.options).forEach(function (opcao) {
                if (opcao.value === '') return; // A opção "Selecione..." não entra na busca
                const conteudo = opcao.textContent.toLowerCase();
                const combina = texto === '' || conteudo.includes(texto) || (numeros !== '' && conteudo.replace(/\D/g, '').includes(numeros));
                opcao.hidden = !combina;
                if (combina) visiveis.push(opcao);
            });
            if (visiveis.length === 1 && texto !== '') lista.value = visiveis[0].value;
        });
    });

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