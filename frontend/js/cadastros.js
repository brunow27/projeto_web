montarTopo("cadastros.html");

// Cada recurso descreve seus campos; a mesma tela faz o CRUD dos três.
const RECURSOS = {
  categorias: {
    singular: "categoria",
    campos: [
      { nome: "nome", rotulo: "Nome" },
      { nome: "valorDiaria", rotulo: "Diária (R$)", tipo: "number", moeda: true },
      { nome: "valorMultaDia", rotulo: "Multa por dia de atraso (R$)", tipo: "number", moeda: true },
      { nome: "caucao", rotulo: "Caução (R$)", tipo: "number", moeda: true },
    ],
  },
  filiais: {
    singular: "filial",
    campos: [
      { nome: "nome", rotulo: "Nome" },
      { nome: "cidade", rotulo: "Cidade" },
      { nome: "endereco", rotulo: "Endereço" },
      { nome: "telefone", rotulo: "Telefone" },
    ],
  },
  opcionais: {
    singular: "opcional",
    campos: [
      { nome: "nome", rotulo: "Nome" },
      { nome: "valorDia", rotulo: "Valor por dia (R$)", tipo: "number", moeda: true },
    ],
  },
};

const form = document.getElementById("form");
const linhas = document.getElementById("linhas");
let recurso = "categorias";
let paginaAtual = 0;
let editandoId = null;

function montarAbas() {
  const nomes = { categorias: "Categorias", filiais: "Filiais", opcionais: "Opcionais" };
  const abas = document.getElementById("abas");
  abas.innerHTML = Object.keys(RECURSOS).map((r) =>
    `<button data-recurso="${r}" class="${r === recurso ? "ativa" : ""}">${nomes[r]}</button>`).join("");
  abas.querySelectorAll("button").forEach((b) => b.addEventListener("click", () => trocar(b.dataset.recurso)));
}

function montarFormulario() {
  const cfg = RECURSOS[recurso];
  form.innerHTML = cfg.campos.map((c) => `
    <div class="campo">
      <label for="f_${c.nome}">${c.rotulo}</label>
      <input id="f_${c.nome}" name="${c.nome}" ${c.tipo === "number" ? 'type="number" step="0.01" min="0"' : ""}>
      <span class="erro-campo" data-erro="${c.nome}"></span>
    </div>`).join("") + `
    <div class="botoes">
      <button type="submit" class="primario" id="btnSalvar"></button>
      <button type="button" class="secundario" id="btnCancelar">Limpar</button>
    </div>`;
  document.getElementById("btnCancelar").addEventListener("click", limpar);
  document.getElementById("cabecalho").innerHTML =
    `<tr>${cfg.campos.map((c) => `<th>${c.rotulo.replace(" (R$)", "")}</th>`).join("")}<th></th></tr>`;
  limpar();
}

function limpar() {
  form.reset();
  editandoId = null;
  limparErros(form);
  const s = RECURSOS[recurso].singular;
  document.getElementById("tituloForm").textContent = `Nova ${s}`.replace("Nova opcional", "Novo opcional");
  document.getElementById("btnSalvar").textContent = "Cadastrar";
}

async function listar(pagina = paginaAtual) {
  const cfg = RECURSOS[recurso];
  const cols = cfg.campos.length + 1;
  try {
    const dados = await apiGet(`/${recurso}?page=${pagina}&size=10&sort=nome`);
    paginaAtual = dados.pagina;
    linhas.innerHTML = dados.conteudo.length ? dados.conteudo.map((item) => `
      <tr>
        ${cfg.campos.map((c) => `<td class="${c.moeda ? "num" : ""}">${c.moeda ? formatarMoeda(item[c.nome]) : escapar(item[c.nome] || "—")}</td>`).join("")}
        <td class="acoes">
          <button class="link" data-editar="${item.id}">Editar</button>
          <button class="link perigo" data-remover="${item.id}" data-nome="${escapar(item.nome)}">Excluir</button>
        </td>
      </tr>`).join("") : `<tr><td colspan="${cols}" class="vazio">Nenhum registro.</td></tr>`;
    rodapePaginacao(document.getElementById("paginacao"), dados, listar);
  } catch (e) {
    linhas.innerHTML = `<tr><td colspan="${cols}" class="vazio">${escapar(e.message)}</td></tr>`;
  }
}

async function editar(id) {
  try {
    const item = await apiGet(`/${recurso}/${id}`);
    limpar();
    editandoId = id;
    RECURSOS[recurso].campos.forEach((c) => (form.elements[c.nome].value = item[c.nome] ?? ""));
    document.getElementById("tituloForm").textContent = `Editando ${item.nome}`;
    document.getElementById("btnSalvar").textContent = "Salvar alterações";
  } catch (e) {
    tratarErro(e);
  }
}

async function remover(id, nome) {
  if (!confirm(`Excluir "${nome}"?`)) return;
  try {
    await apiDelete(`/${recurso}/${id}`);
    avisar(`"${nome}" excluído(a).`);
    if (String(editandoId) === String(id)) limpar();
    listar();
  } catch (e) {
    tratarErro(e);
  }
}

form.addEventListener("submit", async (ev) => {
  ev.preventDefault();
  limparErros(form);
  const corpo = lerFormulario(form);
  RECURSOS[recurso].campos.filter((c) => c.tipo === "number" && corpo[c.nome] != null)
    .forEach((c) => (corpo[c.nome] = Number(corpo[c.nome])));
  try {
    const salvo = editandoId ? await apiPut(`/${recurso}/${editandoId}`, corpo) : await apiPost(`/${recurso}`, corpo);
    avisar(`"${salvo.nome}" ${editandoId ? "atualizado(a)" : "cadastrado(a)"}.`);
    const voltar = editandoId ? paginaAtual : 0;
    limpar();
    listar(voltar);
  } catch (e) {
    tratarErro(e, form);
  }
});

linhas.addEventListener("click", (ev) => {
  const b = ev.target.closest("button");
  if (!b) return;
  if (b.dataset.editar) editar(b.dataset.editar);
  if (b.dataset.remover) remover(b.dataset.remover, b.dataset.nome);
});

function trocar(novo) {
  recurso = novo;
  paginaAtual = 0;
  history.replaceState(null, "", "#" + novo);
  montarAbas();
  montarFormulario();
  listar(0);
}

trocar(RECURSOS[location.hash.slice(1)] ? location.hash.slice(1) : "categorias");
