montarTopo("clientes.html");

const form = document.getElementById("form");
const linhas = document.getElementById("linhas");
const busca = document.getElementById("busca");
let paginaAtual = 0;

const formatarCpf = (cpf) => (cpf || "").replace(/(\d{3})(\d{3})(\d{3})(\d{2})/, "$1.$2.$3-$4");

async function listar(pagina = paginaAtual) {
  try {
    const nome = encodeURIComponent(busca.value.trim());
    const dados = await apiGet(`/clientes?nome=${nome}&page=${pagina}&size=10&sort=nome`);
    paginaAtual = dados.pagina;
    linhas.innerHTML = dados.conteudo.length ? dados.conteudo.map((c) => `
      <tr>
        <td><strong>${escapar(c.nome)}</strong><br><span style="color:var(--suave);font-size:13px">${escapar(c.endereco || "")}</span></td>
        <td class="num">${formatarCpf(c.cpf)}</td>
        <td>${escapar(c.telefone || "—")}</td>
        <td>${escapar(c.categoriaCnh)} · ${formatarData(c.validadeCnh)}
          <span class="etiqueta ${c.cnhValida ? "" : "ruim"}">${c.cnhValida ? "válida" : "vencida"}</span></td>
        <td class="acoes">
          <button class="link" data-editar="${c.id}">Editar</button>
          <button class="link perigo" data-remover="${c.id}" data-nome="${escapar(c.nome)}">Excluir</button>
        </td>
      </tr>`).join("") : `<tr><td colspan="5" class="vazio">Nenhum cliente encontrado.</td></tr>`;
    rodapePaginacao(document.getElementById("paginacao"), dados, listar);
  } catch (e) {
    linhas.innerHTML = `<tr><td colspan="5" class="vazio">${escapar(e.message)}</td></tr>`;
  }
}

function limpar() {
  form.reset();
  form.codigo.value = "";
  limparErros(form);
  document.getElementById("tituloForm").textContent = "Novo cliente";
  document.getElementById("btnSalvar").textContent = "Cadastrar";
}

async function editar(id) {
  try {
    const c = await apiGet(`/clientes/${id}`);
    limpar();
    form.codigo.value = c.id;
    form.nome.value = c.nome;
    form.cpf.value = formatarCpf(c.cpf);
    form.telefone.value = c.telefone || "";
    form.endereco.value = c.endereco || "";
    form.numeroCnh.value = c.numeroCnh || "";
    form.categoriaCnh.value = c.categoriaCnh || "B";
    form.validadeCnh.value = c.validadeCnh || "";
    document.getElementById("tituloForm").textContent = `Editando ${c.nome}`;
    document.getElementById("btnSalvar").textContent = "Salvar alterações";
    form.nome.focus();
  } catch (e) {
    tratarErro(e);
  }
}

async function remover(id, nome) {
  if (!confirm(`Excluir o cliente ${nome}?`)) return;
  try {
    await apiDelete(`/clientes/${id}`);
    avisar(`Cliente ${nome} excluído.`);
    if (form.codigo.value === String(id)) limpar();
    listar();
  } catch (e) {
    tratarErro(e);
  }
}

form.addEventListener("submit", async (ev) => {
  ev.preventDefault();
  limparErros(form);
  const d = lerFormulario(form);
  const corpo = {
    nome: d.nome, cpf: d.cpf, telefone: d.telefone, endereco: d.endereco,
    numeroCnh: d.numeroCnh, categoriaCnh: d.categoriaCnh, validadeCnh: d.validadeCnh,
  };
  try {
    const salvo = d.codigo ? await apiPut(`/clientes/${d.codigo}`, corpo) : await apiPost("/clientes", corpo);
    avisar(d.codigo ? `Cliente ${salvo.nome} atualizado.` : `Cliente ${salvo.nome} cadastrado.`);
    limpar();
    listar(d.codigo ? paginaAtual : 0);
  } catch (e) {
    tratarErro(e, form);
  }
});

let espera;
busca.addEventListener("input", () => {
  clearTimeout(espera);
  espera = setTimeout(() => listar(0), 300);
});
document.getElementById("btnCancelar").addEventListener("click", limpar);
linhas.addEventListener("click", (ev) => {
  const b = ev.target.closest("button");
  if (!b) return;
  if (b.dataset.editar) editar(b.dataset.editar);
  if (b.dataset.remover) remover(b.dataset.remover, b.dataset.nome);
});

listar(0);
