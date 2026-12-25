// Listagem de entradas ou de saídas. A página informa qual delas em <body data-lista="entradas|saidas">.

const LISTA = document.body.dataset.lista;
const NOME_LISTA = LISTA === 'entradas' ? 'entrada' : 'saída';
const TAMANHO_PAGINA = 20;

let paginaAtual = 0;
let periodoAplicado = new URLSearchParams(); // muda só ao filtrar ou limpar, não enquanto a data é digitada
let ultimaConsulta = 0;

function criarLinha(movimentacao) {
  const linha = document.createElement('tr');
  linha.append(
    celula(formatarData(movimentacao.data)),
    celula(movimentacao.descricao, 'descricao'),
    // Entradas mostram quem enviou; saídas mostram quem recebeu
    celulaOpcional(LISTA === 'entradas' ? movimentacao.pagador : movimentacao.recebedor),
    celulaStatus(movimentacao.status),
    celula(formatarMoeda(movimentacao.valor), classeDoValor(movimentacao.tipo)),
    celulaDetalhes(movimentacao)
  );
  return linha;
}

function atualizarPaginacao(pagina) {
  const total = pagina.total + ' ' + NOME_LISTA + (pagina.total === 1 ? '' : 's');
  document.getElementById('paginacao-texto').textContent =
    'Página ' + (pagina.pagina + 1) + ' de ' + pagina.totalPaginas + ' (' + total + ')';
  document.getElementById('btn-anterior').disabled = pagina.pagina === 0;
  document.getElementById('btn-proxima').disabled = pagina.pagina + 1 >= pagina.totalPaginas;
}

async function carregarPagina(numero) {
  const consulta = ++ultimaConsulta;
  const lista = document.getElementById('lista');

  paginaAtual = numero;
  lista.hidden = true;
  mostrarCarregando();

  const parametros = new URLSearchParams(periodoAplicado);
  const temFiltro = periodoAplicado.size > 0;
  parametros.set('pagina', numero);
  parametros.set('tamanho', TAMANHO_PAGINA);

  try {
    const pagina = await api('/api/financeiro/' + LISTA + '?' + parametros);
    if (consulta !== ultimaConsulta) {
      return; // o filtro ou a página mudou enquanto esta consulta carregava
    }

    if (pagina.itens.length === 0) {
      if (numero > 0) {
        // A lista diminuiu desde a última consulta: volta para a última página existente
        await carregarPagina(Math.min(numero - 1, Math.max(0, pagina.totalPaginas - 1)));
        return;
      }
      mostrarAviso(temFiltro
        ? 'Nenhuma ' + NOME_LISTA + ' encontrada no período informado.'
        : 'Ainda não há ' + NOME_LISTA + 's registradas.');
      return;
    }

    document.getElementById('corpo-movimentacoes').replaceChildren(...pagina.itens.map(criarLinha));
    atualizarPaginacao(pagina);
    document.getElementById('aviso').hidden = true;
    lista.hidden = false;
  } catch (e) {
    if (consulta === ultimaConsulta) {
      tratarErroFinanceiro(e);
    }
  }
}

function aplicarPeriodo() {
  periodoAplicado = lerPeriodo();
  carregarPagina(0);
}

document.addEventListener('DOMContentLoaded', () => {
  prepararFiltro(aplicarPeriodo, () => carregarPagina(paginaAtual));
  document.getElementById('btn-anterior').addEventListener('click', () => carregarPagina(paginaAtual - 1));
  document.getElementById('btn-proxima').addEventListener('click', () => carregarPagina(paginaAtual + 1));
  aplicarPeriodo();
});
