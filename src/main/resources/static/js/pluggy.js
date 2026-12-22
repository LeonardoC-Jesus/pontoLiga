
const botaoConectar = document.getElementById("btnConectar");
const mensagem = document.getElementById("mensagem");

botaoConectar.addEventListener("click", async () => {

    try {

        mensagem.textContent = "Preparando conexão...";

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
                    mensagem.textContent = "Conta bancária conectada e registrada com sucesso!";

                } catch(erro) {
                    console.error(erro);
                    document.getElementById("mensagem").textContent = "A conta foi conectada, mas não foi possível registrá-la.";
                }

            },

            onError: (erro) => {

                mensagem.textContent =
                    "Erro na conexão: " + erro.message;

            },

            onClose: () => {

                console.log("Widget fechado.");

            }

        });

        pluggyConnect.init();

    } catch (erro) {

        mensagem.textContent = erro.message;
        console.error(erro);

    }

});
