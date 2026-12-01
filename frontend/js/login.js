if (tokenAtual()) location.replace("index.html");

const loginArea = document.getElementById("loginArea");
const registroArea = document.getElementById("registroArea");
const mensagemAuth = document.getElementById("mensagemAuth");

document.getElementById("mostrarRegistro").addEventListener("click", () => {
  loginArea.hidden = true;
  registroArea.hidden = false;
  mensagemAuth.textContent = "";
});
document.getElementById("mostrarLogin").addEventListener("click", () => {
  registroArea.hidden = true;
  loginArea.hidden = false;
  mensagemAuth.textContent = "";
});

document.getElementById("formLogin").addEventListener("submit", async (event) => {
  event.preventDefault();
  mensagemAuth.textContent = "";
  const dados = lerFormulario(event.currentTarget);
  try {
    const auth = await apiPost("/auth/login", dados);
    salvarSessao(auth);
    location.href = "index.html";
  } catch (erro) {
    mensagemAuth.textContent = erro.message;
  }
});

document.getElementById("formRegistro").addEventListener("submit", async (event) => {
  event.preventDefault();
  mensagemAuth.textContent = "";
  const dados = lerFormulario(event.currentTarget);
  try {
    const auth = await apiPost("/auth/registro", dados);
    salvarSessao(auth);
    location.href = "index.html";
  } catch (erro) {
    mensagemAuth.textContent = erro.message;
  }
});
