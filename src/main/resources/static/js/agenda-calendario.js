// Calendário da página Horários (agenda/list.html), com a biblioteca FullCalendar.
// Fica fora do HTML para não misturar JavaScript com a página
document.addEventListener('DOMContentLoaded', function () {
    // Valores do Java (data e filtros), que o Thymeleaf escreve nos atributos data- da div do calendário (agenda/list.html).
    // Atributo ausente (filtro vazio) vira undefined
    const div = document.getElementById('calendario');
    const dataInicial = div.dataset.data;
    const especialidade = div.dataset.especialidade;
    const medico = div.dataset.medico;
    const remarcar = div.dataset.remarcar; // Id do agendamento sendo remarcado (ausente no uso normal)
    const retorno = div.dataset.retorno;   // Id da consulta cujo retorno está sendo marcado (ausente no uso normal)

    // Endereço dos eventos com os filtros. O FullCalendar acrescenta start e end sozinho
    const filtros = new URLSearchParams();
    if (especialidade) filtros.append('especialidade', especialidade);
    if (medico) filtros.append('medico', medico);

    // Feriados de data fixa (mês-dia, nome), por enquanto escritos aqui: nacionais, do Tocantins e de Palmas.
    // Os que mudam de data todo ano (Carnaval, Sexta-feira Santa, Corpus Christi) ficam de fora
    const feriados = [
        ['01-01', 'Confraternização Universal'], ['04-21', 'Tiradentes'], ['05-01', 'Dia do Trabalho'],
        ['09-07', 'Independência do Brasil'], ['10-12', 'Nossa Senhora Aparecida'], ['11-02', 'Finados'],
        ['11-15', 'Proclamação da República'], ['11-20', 'Dia da Consciência Negra'], ['12-25', 'Natal'],
        ['03-19', 'São José, padroeiro de Palmas'], ['05-20', 'Aniversário de Palmas'],
        ['08-15', 'Senhor do Bonfim (TO)'], ['09-08', 'Nossa Senhora da Natividade (TO)'],
        ['10-05', 'Criação do Estado do Tocantins (TO)']
    ];

    // Fonte de eventos do FullCalendar: recebe o período da tela (info.start e info.end) e devolve os feriados
    // de cada ano desse período (pode ter dois anos, como dezembro e janeiro). display: 'background' pinta o fundo do dia
    // de laranja claro (rgba: o 0.3 é a transparência)
    function feriadosDoPeriodo(info, sucesso) {
        const eventos = [];
        for (let ano = info.start.getFullYear(); ano <= info.end.getFullYear(); ano++)
            feriados.forEach(f => eventos.push({ title: f[1], start: ano + '-' + f[0], display: 'background', color: 'rgba(240, 173, 78, 0.3)' }));
        sucesso(eventos);
    }

    // Equipe: "Somente livres" esconde os horários agendados. O secretário e o administrador abrem assim (data-livres); o médico, em "Todos".
    // O paciente nunca recebe horários agendados, então não tem os botões
    let somenteLivres = div.dataset.livres === 'true';

    function horarios(info, sucesso, falha) {
        const url = '/agenda/eventos?' + filtros.toString() + '&start=' + encodeURIComponent(info.startStr) + '&end=' + encodeURIComponent(info.endStr);
        fetch(url).then(r => r.json())
            .then(lista => sucesso(somenteLivres ? lista.filter(e => e.situacao === 'DISPONIVEL') : lista))
            .catch(falha);
    }

    const calendario = new FullCalendar.Calendar(document.getElementById('calendario'), {
        locale: 'pt-br',
        initialView: 'dayGridMonth',
        initialDate: dataInicial,
        headerToolbar: { left: 'prev,next today', center: 'title', right: 'dayGridMonth,timeGridWeek,timeGridDay,listWeek' },
        height: 'auto',
        dayMaxEvents: 3,          // No mês, mostra até 3 horários por dia e um link "+ mais"
        slotMinTime: '06:00:00',  // Na semana e no dia, a grade começa às 6h (e vai até a meia-noite)
        allDaySlot: false,
        eventTimeFormat: { hour: '2-digit', minute: '2-digit' },
        // Duas fontes de eventos: os horários (JSON do AgendaController) e os feriados (função acima)
        eventSources: [horarios, feriadosDoPeriodo],

        // Chamado sempre que o período da tela muda (setas, "hoje", troca de visão): guarda o primeiro dia
        // do período no campo escondido do filtro, no formato 2027-01-01 que o AgendaController lê
        datesSet: function (info) {
            const campo = document.getElementById('filtro-data');
            if (campo) campo.value = calendario.formatIso(info.view.currentStart, true);
        },

        // Sempre que os horários do período chegam: se nenhum está livre, mostra o aviso
        eventsSet: function (eventos) {
            const aviso = document.getElementById('aviso-sem-livres');
            if (aviso) aviso.classList.toggle('d-none', eventos.some(e => e.extendedProps.situacao === 'DISPONIVEL'));
        },

        // Clique em um horário: preenche e abre a janela de detalhes
        eventClick: function (info) {
            const e = info.event;
            if (e.display === 'background') return; // Feriado: não abre a janela de detalhes
            const p = e.extendedProps;
            const livre = p.situacao === 'DISPONIVEL';

            document.getElementById('detalhes-titulo').textContent =
                e.start.toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' }) + ' às ' +
                e.end.toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' });
            document.getElementById('detalhe-data').textContent =
                e.start.toLocaleDateString('pt-BR', { weekday: 'long', day: '2-digit', month: '2-digit', year: 'numeric' });
            document.getElementById('detalhe-medico').textContent = p.medico;
            document.getElementById('detalhe-especialidade').textContent = p.especialidade;
            document.getElementById('detalhe-valor').textContent = p.valor.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
            document.getElementById('detalhe-situacao').textContent = livre ? 'Livre' : 'Agendado';
            document.getElementById('detalhe-paciente').textContent = p.paciente || '';

            // Mostra só os botões que valem para o horário (os que o perfil não pode usar nem existem na página)
            document.querySelectorAll('.detalhe-livre').forEach(el => el.classList.toggle('d-none', !livre));
            document.querySelectorAll('.detalhe-agendado').forEach(el => el.classList.toggle('d-none', livre));

            const agendar = document.getElementById('botao-agendar');
            if (agendar) agendar.href = '/agendamentos/form/' + e.id + (remarcar ? '?remarcar=' + remarcar : (retorno ? '?retorno=' + retorno : ''));
            const agendarId = document.getElementById('agendar-agenda-id');
            if (agendarId) agendarId.value = e.id;
            const excluir = document.getElementById('form-excluir');
            if (excluir) excluir.action = '/agenda/remove/' + e.id;

            bootstrap.Modal.getOrCreateInstance(document.getElementById('detalhes')).show();
        }
    });
    calendario.render();

    // Botões Somente livres / Todos os horários (só existem para a equipe)
    const botaoLivres = document.getElementById('ver-livres');
    const botaoTodos = document.getElementById('ver-todos');
    function marcaBotoes() {
        if (!botaoLivres) return;
        botaoLivres.classList.toggle('active', somenteLivres);
        botaoTodos.classList.toggle('active', !somenteLivres);
    }
    if (botaoLivres) {
        botaoLivres.addEventListener('click', function () { somenteLivres = true; marcaBotoes(); calendario.refetchEvents(); });
        botaoTodos.addEventListener('click', function () { somenteLivres = false; marcaBotoes(); calendario.refetchEvents(); });
        marcaBotoes();
    }
});
