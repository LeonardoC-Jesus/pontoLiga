// Resumo financeiro: totais do período e últimas movimentações.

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

document.addEventListener('DOMContentLoaded', () => {
  prepararFiltro(carregarResumo);
  carregarResumo();
});
