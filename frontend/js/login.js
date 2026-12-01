(() => {
  const API_URL = localStorage.getItem("locafacil.api") || "http://localhost:8080";
  const TOKEN_KEY = "locafacil.token";
  const USER_KEY = "locafacil.usuario";

  function exibirMensagem(texto, erro = true) {
    const elemento = document.getElementById("mensagemAuth");
    if (!elemento) return;
    elemento.textContent = texto;
    elemento.style.color = erro ? "#b42318" : "#067647";
    elemento.style.display = "block";
    elemento.setAttribute("role", "alert");
  }

  function limparMensagem() {
    const elemento = document.getElementById("mensagemAuth");
    if (elemento) {
      elemento.textContent = "";
      elemento.style.display = "none";
    }
  }

  function lerFormulario(formulario) {
    const dados = {};
    for (const [chave, valor] of new FormData(formulario).entries()) {
      const texto = String(valor).trim();
      dados[chave] = texto === "" ? null : texto;
    }
    return dados;
  }

  function definirCarregamento(botao, carregando, textoOriginal) {
    botao.disabled = carregando;
    botao.textContent = carregando ? "Aguarde..." : textoOriginal;
  }

  async function enviar(caminho, dados) {
    let resposta;
    try {
      resposta = await fetch(API_URL + caminho, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          "Accept": "application/json"
        },
        body: JSON.stringify(dados)
      });
    } catch (erro) {
      throw new Error(
        "Não foi possível conectar à API em " + API_URL +
        ". Confirme se o Spring Boot está rodando na porta 8080."
      );
    }

    const texto = await resposta.text();
    let corpo = {};
    try {
      corpo = texto ? JSON.parse(texto) : {};
    } catch {
      corpo = { mensagem: texto || "A API retornou uma resposta inválida." };
    }

    if (!resposta.ok) {
      const mensagem = corpo.mensagem || corpo.message ||
        (resposta.status === 401 ? "E-mail ou senha inválidos." : "Erro HTTP " + resposta.status);
      const erro = new Error(mensagem);
      erro.status = resposta.status;
      erro.campos = corpo.campos || {};
      throw erro;
    }

    return corpo;
  }

  function iniciar() {
    const loginArea = document.getElementById("loginArea");
    const registroArea = document.getElementById("registroArea");
    const formularioLogin = document.getElementById("formLogin");
    const formularioRegistro = document.getElementById("formRegistro");
    const botaoMostrarRegistro = document.getElementById("mostrarRegistro");
    const botaoMostrarLogin = document.getElementById("mostrarLogin");

    if (!loginArea || !registroArea || !formularioLogin || !formularioRegistro ||
        !botaoMostrarRegistro || !botaoMostrarLogin) {
      exibirMensagem("Não foi possível preparar a tela de autenticação. Atualize a página.", true);
      console.error("LocaFácil: elementos do formulário não encontrados.");
      return;
    }

    botaoMostrarRegistro.addEventListener("click", () => {
      limparMensagem();
      loginArea.hidden = true;
      registroArea.hidden = false;
    });

    botaoMostrarLogin.addEventListener("click", () => {
      limparMensagem();
      registroArea.hidden = true;
      loginArea.hidden = false;
    });

    formularioLogin.addEventListener("submit", async (evento) => {
      evento.preventDefault();
      limparMensagem();

      if (!formularioLogin.reportValidity()) return;

      const botao = formularioLogin.querySelector('button[type="submit"]');
      const textoOriginal = botao.textContent;
      definirCarregamento(botao, true, textoOriginal);

      try {
        const dados = lerFormulario(formularioLogin);
        const sessao = await enviar("/auth/login", dados);

        if (!sessao.accessToken || !sessao.usuario) {
          throw new Error("A API respondeu, mas não retornou o token e os dados do usuário.");
        }

        localStorage.setItem(TOKEN_KEY, sessao.accessToken);
        localStorage.setItem(USER_KEY, JSON.stringify(sessao.usuario));
        window.location.assign("index.html");
      } catch (erro) {
        exibirMensagem(erro.message || "Não foi possível realizar o login.");
        console.error("Falha no login:", erro);
      } finally {
        definirCarregamento(botao, false, textoOriginal);
      }
    });

    formularioRegistro.addEventListener("submit", async (evento) => {
      evento.preventDefault();
      limparMensagem();

      if (!formularioRegistro.reportValidity()) return;

      const botao = formularioRegistro.querySelector('button[type="submit"]');
      const textoOriginal = botao.textContent;
      definirCarregamento(botao, true, textoOriginal);

      try {
        const dados = lerFormulario(formularioRegistro);
        const sessao = await enviar("/auth/registro", dados);

        if (!sessao.accessToken || !sessao.usuario) {
          throw new Error("A API respondeu, mas não retornou o token e os dados do usuário.");
        }

        localStorage.setItem(TOKEN_KEY, sessao.accessToken);
        localStorage.setItem(USER_KEY, JSON.stringify(sessao.usuario));
        window.location.assign("index.html");
      } catch (erro) {
        exibirMensagem(erro.message || "Não foi possível criar a conta.");
        console.error("Falha no cadastro:", erro);
      } finally {
        definirCarregamento(botao, false, textoOriginal);
      }
    });

    console.info("LocaFácil: eventos de login e cadastro registrados.");
  }

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", iniciar, { once: true });
  } else {
    iniciar();
  }
})();