
const botaoConectar = document.getElementById("btnConectar");
const mensagem = document.getElementById("mensagem");
const caixaErro = document.getElementById("erro");

function mostrarMensagem(texto) {
    caixaErro.hidden = true;
    mensagem.textContent = texto;
    mensagem.hidden = false;
}

// Usa a mesma caixa de erro das outras páginas (mostrarErro, do api.js)
function mostrarFalha(texto) {
    mensagem.hidden = true;
    mostrarErro(texto);
}

botaoConectar.addEventListener("click", async () => {

    try {

        mostrarMensagem("Preparando conexão...");

        // Solicita um Connect Token ao nosso backend
  
        const dados = await api('/api/pluggy/connect-token', {
            method: 'POST'
        });

        console.log("Connect Token recebido com sucesso.");

        // Inicializa o widget da Pluggy
        const pluggyConnect = new PluggyConnect({

            connectToken: dados.accessToken,

            // Disponibiliza o Pluggy Bank para testes
            includeSandbox: true,

            onSuccess: async ({ item }) => {

                console.log("Conexão concluída");

                try {
                    const conexao = await api('/api/conexao-bancaria', {
                        method: 'POST',
                        corpo: {
                            itemId: item.id
                        }
                    });

                    console.log("Conexão registrada:", conexao);
                    mostrarMensagem("Conta bancária conectada e registrada com sucesso!");

                } catch(erro) {
                    console.error(erro);
                    mostrarFalha("A conta foi conectada, mas não foi possível registrá-la.");
                }

            },

            onError: (erro) => {

                mostrarFalha("Erro na conexão: " + erro.message);

            },

            onClose: () => {

                console.log("Widget fechado.");

            }

        });

        pluggyConnect.init();

    } catch (erro) {

        mostrarFalha(erro.message);
        console.error(erro);

    }

});
