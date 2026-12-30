// Funções comuns às páginas do módulo financeiro: formatação, estados da tela e detalhes da movimentação.

const FORMATO_MOEDA = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });
const FORMATO_HORA = new Intl.DateTimeFormat('pt-BR', {
  timeZone: 'America/Bahia', hour: '2-digit', minute: '2-digit',
});

const NOMES_TIPO = { ENTRADA: 'Entrada', SAIDA: 'Saída' };
const NOMES_STATUS = { PENDENTE: 'Pendente', EFETIVADA: 'Efetivada' };

/* ---------- Aba aberta ---------- */

// Resumo, Entradas e Saídas são abas de extrato.html, a página financeira que o backend libera ao MEMBER.
// "entradas", "saidas" ou null (resumo).
const LISTA = ['entradas', 'saidas'].find((l) => l === new URLSearchParams(window.location.search).get('lista')) || null;

function marcarAbaAtiva() {
  const aba = document.querySelector('#abas [data-aba="' + (LISTA || 'resumo') + '"]');
  aba.classList.add('ativo');
  aba.setAttribute('aria-current', 'page');
}

/* ---------- Formatação ---------- */

function formatarMoeda(valor) {
  return FORMATO_MOEDA.format(valor);
}

// O valor chega sempre positivo; o sinal vem do tipo da movimentação.
function formatarValorComSinal(movimentacao) {
  return (movimentacao.tipo === 'SAIDA' ? '- ' : '+ ') + formatarMoeda(movimentacao.valor);
}

// Recebe AAAA-MM-DD. Não usa Date para o fuso do navegador não mudar o dia.
function formatarData(data) {
  return data.split('-').reverse().join('/');
}

// Meia-noite UTC em ponto significa que o banco informou só a data (mesma regra da importação).
function formatarHora(dataHora) {
  const instante = new Date(dataHora);
  if (instante.getTime() % 86400000 === 0) {
    return null;
  }
  return FORMATO_HORA.format(instante);
}

function classeDoValor(tipo) {
  return tipo === 'SAIDA' ? 'valor valor-saida' : 'valor';
}

/* ---------- Criação de elementos ---------- */

function celulaOpcional(texto) {
  return texto ? celula(texto) : celula('Não informado', 'sem-dado');
}

function celulaStatus(status) {
  if (status !== 'PENDENTE') {
    return celula(NOMES_STATUS[status] || status);
  }
  const td = document.createElement('td');
  const selo = document.createElement('span');
  selo.className = 'selo-pendente';
  selo.textContent = NOMES_STATUS.PENDENTE;
  td.append(selo);
  return td;
}

function celulaDetalhes(movimentacao) {
  const td = document.createElement('td');
  const botao = document.createElement('button');
  botao.type = 'button';
  botao.className = 'btn btn-claro btn-pequeno';
  botao.textContent = 'Detalhes';
  botao.setAttribute('aria-label', 'Detalhes de ' + movimentacao.descricao);
  botao.addEventListener('click', () => abrirDetalhes(movimentacao.id));
  td.append(botao);
  return td;
}

/* ---------- Estados da tela: carregando, vazio e erro ---------- */

function mostrarAviso(mensagem) {
  const aviso = document.getElementById('aviso');
  aviso.textContent = mensagem;
  aviso.hidden = false;
}

function mostrarCarregando() {
  document.getElementById('erro').hidden = true;
  document.getElementById('btn-tentar').hidden = true;
  mostrarAviso('Carregando...');
}

function mensagemDoFinanceiro(erro) {
  if (erro.status === 403) {
    return 'Acesso negado. Seu usuário não tem permissão para consultar os dados financeiros.';
  }
  return erro.message;
}

function tratarErroFinanceiro(erro) {
  document.getElementById('aviso').hidden = true;
  mostrarErro(mensagemDoFinanceiro(erro));

  if (erro.status === 403) {
    // Sem permissão, filtros e abas não teriam utilidade.
    document.getElementById('abas').hidden = true;
    document.getElementById('form-filtro').hidden = true;
  } else if (erro.status !== 401) {
    document.getElementById('btn-tentar').hidden = false;
  }
}

/* ---------- Filtro por período ---------- */

function lerPeriodo() {
  const parametros = new URLSearchParams();
  const de = document.getElementById('filtro-de').value;
  const ate = document.getElementById('filtro-ate').value;
  if (de) {
    parametros.set('de', de);
  }
  if (ate) {
    parametros.set('ate', ate);
  }
  return parametros;
}

function periodoValido() {
  const { validity: validadeDe, value: de } = document.getElementById('filtro-de');
  const { validity: validadeAte, value: ate } = document.getElementById('filtro-ate');
  const erro = document.getElementById('erro-filtro');

  if (validadeDe.badInput || validadeAte.badInput) {
    erro.textContent = 'Preencha a data completa ou deixe o campo vazio.';
  } else if (de && ate && de > ate) {
    erro.textContent = 'A data inicial deve ser anterior ou igual à data final.';
  } else {
    erro.hidden = true;
    return true;
  }
  erro.hidden = false;
  return false;
}

// Liga o filtro à função que carrega os dados da página. "repetir" é o que o botão "Tentar novamente"
// faz; sem ele, o botão carrega de novo com o período que estiver nos campos.
function prepararFiltro(carregar, repetir) {
  const formulario = document.getElementById('form-filtro');
  const carregarSeValido = () => {
    if (periodoValido()) {
      carregar();
    }
  };

  formulario.addEventListener('submit', (evento) => {
    evento.preventDefault();
    carregarSeValido();
  });
  document.getElementById('btn-limpar').addEventListener('click', () => {
    formulario.reset();
    document.getElementById('erro-filtro').hidden = true;
    carregar();
  });
  document.getElementById('btn-tentar').addEventListener('click', repetir || carregarSeValido);
}

/* ---------- Detalhes da movimentação ---------- */

let detalheSolicitado = 0;

function preencherDetalhe(id, texto) {
  const campo = document.getElementById(id);
  campo.textContent = texto || 'Não informado';
  campo.classList.toggle('sem-dado', !texto);
}

async function abrirDetalhes(id) {
  const solicitacao = ++detalheSolicitado;
  const carregando = document.getElementById('detalhe-carregando');
  const erro = document.getElementById('erro-detalhe');
  const dados = document.getElementById('detalhe-dados');

  carregando.hidden = false;
  erro.hidden = true;
  dados.hidden = true;

  const modal = document.getElementById('modal-detalhes');
  if (!modal.open) {
    modal.showModal();
  }

  try {
    const movimentacao = await api('/api/financeiro/movimentacoes/' + encodeURIComponent(id));
    if (solicitacao !== detalheSolicitado) {
      return; // outra movimentação foi aberta enquanto esta carregava
    }

    const valor = document.getElementById('detalhe-valor');
    valor.textContent = formatarValorComSinal(movimentacao);
    valor.className = 'detalhe-valor ' + classeDoValor(movimentacao.tipo);

    preencherDetalhe('detalhe-descricao', movimentacao.descricao);
    preencherDetalhe('detalhe-tipo', NOMES_TIPO[movimentacao.tipo]);
    preencherDetalhe('detalhe-status', NOMES_STATUS[movimentacao.status]);
    preencherDetalhe('detalhe-data', formatarData(movimentacao.data));
    preencherDetalhe('detalhe-hora', formatarHora(movimentacao.dataHora));
    preencherDetalhe('detalhe-remetente', movimentacao.pagador);
    preencherDetalhe('detalhe-destinatario', movimentacao.recebedor);
    preencherDetalhe('detalhe-categoria', movimentacao.categoria);
    preencherDetalhe('detalhe-metodo', movimentacao.metodoPagamento);
    dados.hidden = false;
  } catch (e) {
    if (solicitacao !== detalheSolicitado) {
      return;
    }
    erro.textContent = mensagemDoFinanceiro(e);
    erro.hidden = false;
  }
  carregando.hidden = true;
}

document.addEventListener('DOMContentLoaded', () => {
  marcarAbaAtiva();
  document.getElementById('btn-fechar').addEventListener('click', () => {
    document.getElementById('modal-detalhes').close();
  });
});
