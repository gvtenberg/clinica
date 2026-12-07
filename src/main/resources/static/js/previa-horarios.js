/* Prévia do formulário "Gerar horários" (agenda/form.html): repete no navegador a mesma conta do método
   gerar do AgendaController, sem consultar o banco. Por isso diz "até": os horários que já existem ou
   já passaram são pulados só no servidor */

document.addEventListener('DOMContentLoaded', function () {
    const form = document.querySelector('form[action$="/agenda/gerar"]');
    const previa = document.getElementById('previa');
    if (!form || !previa) return; // Não é a página "Gerar horários"

    // "08:30" vira 510 (minutos desde a meia-noite), como no controller
    function minutos(campo) {
        const v = document.getElementById(campo).value;
        if (!v) return null;
        const [h, m] = v.split(':');
        return Number(h) * 60 + Number(m);
    }

    function hora(min) {
        return String(Math.floor(min / 60)).padStart(2, '0') + ':' + String(min % 60).padStart(2, '0');
    }

    function atualiza() {
        // Duração: o campo do formulário (vem preenchido com a do médico)
        const duracao = Number(document.getElementById('duracaoConsulta').value) || 0;

        const de = document.getElementById('dataInicio').value;
        const ate = document.getElementById('dataFim').value;
        const inicio = minutos('horaInicio'), fim = minutos('horaFim');

        if (!duracao || !de || !ate || inicio === null || fim === null || ate < de || fim <= inicio) {
            previa.textContent = 'Preencha o médico, o período e a jornada para ver a prévia.';
            return;
        }

        // Horários de um dia (iguais em todos os dias escolhidos)
        const horarios = [];
        for (let m = inicio; m + duracao <= fim; m += duracao)
            horarios.push(m);
        // Segundo turno opcional
        const inicio2 = minutos('horaInicio2'), fim2 = minutos('horaFim2');
        if (inicio2 !== null && fim2 !== null)
            for (let m = inicio2; m + duracao <= fim2; m += duracao)
                horarios.push(m);

        // Dias do período cujo dia da semana está marcado. getDay(): 0 = domingo ... 6 = sábado
        const nomes = ['SUNDAY', 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY'];
        const marcados = Array.from(document.querySelectorAll('input[name="dias"]:checked')).map(c => c.value);
        let dias = 0;
        for (let d = new Date(de + 'T12:00'); d <= new Date(ate + 'T12:00'); d.setDate(d.getDate() + 1))
            if (marcados.includes(nomes[d.getDay()])) dias++;

        const total = dias * horarios.length;
        if (total === 0) {
            previa.textContent = 'Nenhum horário será criado. Confira os dias da semana e a jornada.';
            return;
        }
        previa.textContent = 'Serão criados até ' + total + ' horários: ' + horarios.length + ' por dia, em ' + dias +
            (dias === 1 ? ' dia' : ' dias') + ', de ' + duracao + ' min cada. Primeiro às ' + hora(horarios[0]) +
            ', último terminando às ' + hora(horarios[horarios.length - 1] + duracao) +
            '. Os que já existem ou já passaram serão pulados.';
    }

    form.addEventListener('input', atualiza);
    form.addEventListener('change', atualiza);
    atualiza();
});