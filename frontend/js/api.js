const API_URL = localStorage.getItem("locafacil.api") || "http://localhost:8080";
const TOKEN_KEY = "locafacil.token";
const USER_KEY = "locafacil.usuario";

function tokenAtual() {
  return localStorage.getItem(TOKEN_KEY);
}

function usuarioAtual() {
  try { return JSON.parse(localStorage.getItem(USER_KEY) || "null"); }
  catch { return null; }
}

function salvarSessao(auth) {
  localStorage.setItem(TOKEN_KEY, auth.accessToken);
  localStorage.setItem(USER_KEY, JSON.stringify(auth.usuario));
}

function encerrarSessao() {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
  location.href = "login.html";
}

async function api(metodo, caminho, corpo) {
  const opcoes = { method: metodo, headers: { Accept: "application/json" } };
  const token = tokenAtual();
  if (token) opcoes.headers.Authorization = "Bearer " + token;
  if (corpo instanceof FormData) {
    opcoes.body = corpo;
  } else if (corpo !== undefined) {
    opcoes.headers["Content-Type"] = "application/json";
    opcoes.body = JSON.stringify(corpo);
  }
  let resposta;
  try {
    resposta = await fetch(API_URL + caminho, opcoes);
  } catch {
    const erro = new Error("Não foi possível conectar à API em " + API_URL + ". Ela está rodando?");
    erro.status = 0;
    throw erro;
  }
  if (resposta.status === 204) return null;
  const texto = await resposta.text();
  let dados = null;
  try { dados = texto ? JSON.parse(texto) : null; }
  catch { dados = { mensagem: texto || "Resposta inválida da API" }; }
  if (!resposta.ok) {
    const erro = new Error((dados && dados.mensagem) || "Erro " + resposta.status);
    erro.status = resposta.status;
    erro.campos = (dados && dados.campos) || {};
    if (resposta.status === 401 && !location.pathname.endsWith("/login.html")) {
      localStorage.removeItem(TOKEN_KEY);
      localStorage.removeItem(USER_KEY);
      location.href = "login.html";
    }
    throw erro;
  }
  return dados;
}

const apiGet = (c) => api("GET", c);
const apiPost = (c, d) => api("POST", c, d);
const apiPut = (c, d) => api("PUT", c, d);
const apiPatch = (c, d) => api("PATCH", c, d);
const apiDelete = (c) => api("DELETE", c);

function avisar(mensagem, tipo) {
  let el = document.getElementById("aviso");
  if (!el) {
    el = document.createElement("div");
    el.id = "aviso";
    document.body.appendChild(el);
  }
  el.textContent = mensagem;
  el.className = "mostrar" + (tipo === "erro" ? " erro" : "");
  clearTimeout(el._t);
  el._t = setTimeout(() => (el.className = ""), 4000);
}

function escapar(valor) {
  return String(valor ?? "").replace(/[&<>"']/g, (c) =>
    ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}

const moeda = new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" });
const formatarMoeda = (v) => (v == null ? "—" : moeda.format(v));
const formatarData = (iso) => (iso ? iso.split("-").reverse().join("/") : "—");

function lerFormulario(form) {
  const dados = {};
  for (const el of form.elements) {
    if (!el.name) continue;
    dados[el.name] = el.value.trim() === "" ? null : el.value.trim();
  }
  return dados;
}

function mostrarErrosCampos(form, campos) {
  limparErros(form);
  for (const [nome, msg] of Object.entries(campos || {})) {
    const el = form.elements[nome];
    if (!el) continue;
    el.classList.add("invalido");
    const span = form.querySelector(`[data-erro="${nome}"]`);
    if (span) span.textContent = msg;
  }
}

function limparErros(form) {
  form.querySelectorAll(".invalido").forEach((el) => el.classList.remove("invalido"));
  form.querySelectorAll("[data-erro]").forEach((el) => (el.textContent = ""));
}

function tratarErro(erro, form) {
  if (form && erro.campos && Object.keys(erro.campos).length) mostrarErrosCampos(form, erro.campos);
  avisar(erro.message, "erro");
}

function rodapePaginacao(el, pagina, aoMudar) {
  const total = pagina.totalPaginas || 1;
  el.innerHTML = `
    <span>${pagina.totalElementos} registro(s) — página ${pagina.pagina + 1} de ${total}</span>
    <span>
      <button class="secundario" ${pagina.pagina === 0 ? "disabled" : ""} data-p="${pagina.pagina - 1}">Anterior</button>
      <button class="secundario" ${pagina.pagina + 1 >= total ? "disabled" : ""} data-p="${pagina.pagina + 1}">Próxima</button>
    </span>`;
  el.querySelectorAll("button[data-p]").forEach((b) => b.addEventListener("click", () => aoMudar(Number(b.dataset.p))));
}

function montarTopo(ativa) {
  const usuario = usuarioAtual();
  if (!tokenAtual()) {
    location.replace("login.html");
    return;
  }

  const equipe = usuario && ["ADMIN", "ATENDENTE"].includes(usuario.perfil);
  const links = [["index.html", "Painel"], ["veiculos.html", "Veículos"], ["locacoes.html", "Locações"]];
  if (equipe) links.push(["clientes.html", "Clientes"], ["cadastros.html", "Categorias e filiais"]);
  if (usuario && usuario.perfil === "ADMIN") links.push(["usuarios.html", "Usuários"]);

  const email = usuario && usuario.email ? usuario.email : "";
  const nome = usuario && usuario.nome ? usuario.nome : (email.includes("@") ? email.split("@")[0] : "Usuário");

  const header = document.createElement("header");
  header.className = "topo";
  header.innerHTML = `
    <span class="marca">LocaFácil</span>
    <nav>${links.map(([href, rotulo]) =>
      `<a href="${href}" class="${href === ativa ? "ativo" : ""}">${rotulo}</a>`).join("")}</nav>
    <div class="topo-usuario">
      <span class="boas-vindas">Olá, <strong>${escapar(nome)}</strong></span>
      <a class="link-swagger" href="${API_URL}/swagger-ui.html" target="_blank" rel="noopener noreferrer">Swagger</a>
      <button id="btnSair" class="btn-sair-topo" type="button">Sair</button>
    </div>`;
  document.body.prepend(header);
  document.getElementById("btnSair").addEventListener("click", encerrarSessao);
}
