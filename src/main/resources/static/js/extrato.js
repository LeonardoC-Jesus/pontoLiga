// Resumo financeiro: totais do período, últimas movimentações e sincronização com o banco.

const QUANTIDADE_RECENTES = 5;
let ultimaConsulta = 0;

function preencherResumo(resumo) {
    document.getElementById('total-entradas').textContent = formatarMoeda(resumo.entradas);
    document.getElementById('total-saidas').textContent = formatarMoeda(resumo.saidas);
    document.getElementById('entradas-pendentes').textContent = formatarMoeda(resumo.entradasPendentes);
    document.getElementById('saidas-pendentes').textContent = formatarMoeda(resumo.saidasPendentes);

    const resultado = document.getElementById('total-resultado');
    resultado.textContent = formatarMoeda(resumo.resultado);
    resultado.classList.toggle('valor-saida', resumo.resultado < 0);
}

function criarLinhaRecente(movimentacao) {
    const linha = document.createElement('tr');
    const outraParte = movimentacao.tipo === 'ENTRADA' ? movimentacao.pagador : movimentacao.recebedor;
    linha.append(
        celula(formatarData(movimentacao.data)),
        celula(movimentacao.descricao, 'descricao'),
        celula(NOMES_TIPO[movimentacao.tipo]),
        celulaOpcional(outraParte),
        celulaStatus(movimentacao.status),
        celula(formatarValorComSinal(movimentacao), classeDoValor(movimentacao.tipo)),
        celulaDetalhes(movimentacao)
    );
    return linha;
}

async function carregarResumo() {
    const consulta = ++ultimaConsulta;
    const conteudo = document.getElementById('resumo');
    const recentes = document.getElementById('recentes');

    conteudo.hidden = true;
    recentes.hidden = true;
    mostrarCarregando();

    const periodo = lerPeriodo();
    const parametrosLista = new URLSearchParams(periodo);
    parametrosLista.set('tamanho', QUANTIDADE_RECENTES);

    try {
        const [resumo, pagina] = await Promise.all([
            api('/api/financeiro/resumo?' + periodo),
            api('/api/financeiro/movimentacoes?' + parametrosLista),
        ]);
        if (consulta !== ultimaConsulta) {
            return; // o filtro mudou enquanto esta consulta carregava
        }

        preencherResumo(resumo);
        conteudo.hidden = false;

        if (pagina.itens.length === 0) {
            mostrarAviso(periodo.size > 0
                ? 'Nenhuma movimentação encontrada no período informado.'
                : 'Ainda não há movimentações financeiras registradas.');
            return;
        }

        document.getElementById('corpo-recentes').replaceChildren(...pagina.itens.map(criarLinhaRecente));
        document.getElementById('aviso').hidden = true;
        recentes.hidden = false;
    } catch (e) {
        if (consulta === ultimaConsulta) {
            tratarErroFinanceiro(e);
        }
    }
}

/* ---------- Sincronização com o banco ---------- */

function textoSincronizacao(total) {
    const partes = ['Sincronização concluída: ' + total.novas + (total.novas === 1 ? ' nova' : ' novas')
    + ' e ' + total.atualizadas + (total.atualizadas === 1 ? ' atualizada.' : ' atualizadas.')];
    if (total.rejeitadas > 0) {
        partes.push(total.rejeitadas + (total.rejeitadas === 1 ? ' não pôde ser lida.' : ' não puderam ser lidas.'));
    }
    return partes.join(' ');
}

// Pede ao backend para buscar as transações na Pluggy e guardá-las. Segue o padrão do pluggy.js:
// api() no lugar do fetch, porque ele envia o token CSRF e trata a sessão expirada.
async function sincronizar() {
    const botao = document.getElementById('btn-sincronizar');
    const aviso = document.getElementById('aviso-sincronizacao');
    const erro = document.getElementById('erro-sincronizacao');
    const total = { novas: 0, atualizadas: 0, rejeitadas: 0 };
    let contasSincronizadas = 0;

    botao.disabled = true; // evita pedir duas sincronizações ao mesmo tempo
    erro.hidden = true;
    aviso.textContent = 'Buscando movimentações no banco...';
    aviso.hidden = false;

    try {
        const contas = (await api('/api/conexao-bancaria/contas')).results || [];

        for (const conta of contas) {
            const resultado = await api(
                '/api/conexao-bancaria/sincronizar?accountId=' + encodeURIComponent(conta.id), { method: 'POST' });
            total.novas += resultado.novas;
            total.atualizadas += resultado.atualizadas;
            total.rejeitadas += resultado.rejeitadas.length;
            contasSincronizadas++;
        }
        aviso.textContent = contas.length === 0
            ? 'A conexão bancária não tem nenhuma conta para sincronizar.'
            : textoSincronizacao(total);
    } catch (e) {
        aviso.hidden = true;
        erro.textContent = e.status === 404
            ? 'Nenhuma conta conectada. Conecte a conta bancária no menu "Conexão Bancária".'
            : e.message;
        erro.hidden = false;
    }

    botao.disabled = false;
    if (contasSincronizadas > 0) {
        carregarResumo();
    }
}

document.addEventListener('DOMContentLoaded', () => {
    prepararFiltro(carregarResumo);
    document.getElementById('btn-sincronizar').addEventListener('click', sincronizar);
    carregarResumo();
});
