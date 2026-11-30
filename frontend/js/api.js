// Endereço da API REST (back-end Spring Boot). Altere se a API rodar em outra porta/host.
const API_URL = localStorage.getItem("locafacil.api") || "http://localhost:8080";

/** Chamada HTTP com JSON. Lança um Error com .status e .campos quando a API responde erro. */
async function api(metodo, caminho, corpo) {
  const opcoes = { method: metodo, headers: { Accept: "application/json" } };
  if (corpo instanceof FormData) {
    opcoes.body = corpo; // multipart: o navegador define o Content-Type com o boundary
  } else if (corpo !== undefined) {
    opcoes.headers["Content-Type"] = "application/json";
    opcoes.body = JSON.stringify(corpo);
  }
  let resposta;
  try {
    resposta = await fetch(API_URL + caminho, opcoes);
  } catch (e) {
    const erro = new Error("Não foi possível conectar à API em " + API_URL + ". Ela está rodando?");
    erro.status = 0;
    throw erro;
  }
  if (resposta.status === 204) return null;
  const texto = await resposta.text();
  const dados = texto ? JSON.parse(texto) : null;
  if (!resposta.ok) {
    const erro = new Error((dados && dados.mensagem) || "Erro " + resposta.status);
    erro.status = resposta.status;
    erro.campos = (dados && dados.campos) || {};
    throw erro;
  }
  return dados;
}

const apiGet = (c) => api("GET", c);
const apiPost = (c, d) => api("POST", c, d);
const apiPut = (c, d) => api("PUT", c, d);
const apiDelete = (c) => api("DELETE", c);

// ---------- utilidades de interface ----------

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

/** Lê os campos de um formulário como objeto (inputs vazios viram null). */
function lerFormulario(form) {
  const dados = {};
  for (const el of form.elements) {
    if (!el.name) continue;
    dados[el.name] = el.value.trim() === "" ? null : el.value.trim();
  }
  return dados;
}

/** Mostra os erros por campo devolvidos pela API (HTTP 400). */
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

/** Cabeçalho comum a todas as telas. */
function montarTopo(ativa) {
  const links = [
    ["index.html", "Painel"],
    ["veiculos.html", "Veículos"],
    ["clientes.html", "Clientes"],
    ["cadastros.html", "Categorias e filiais"],
  ];
  const header = document.createElement("header");
  header.className = "topo";
  header.innerHTML = `
    <span class="marca">LocaFácil</span>
    <nav>${links.map(([href, nome]) =>
      `<a href="${href}" class="${href === ativa ? "ativo" : ""}">${nome}</a>`).join("")}</nav>
    <span class="api">API: ${escapar(API_URL)} · <a href="${API_URL}/swagger-ui.html" target="_blank">Swagger</a></span>`;
  document.body.prepend(header);
}
