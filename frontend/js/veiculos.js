montarTopo("veiculos.html");

const form = document.getElementById("form");
const linhas = document.getElementById("linhas");
let paginaAtual = 0;

const ROTULO_STATUS = { DISPONIVEL: "Disponível", ALUGADO: "Alugado", EM_MANUTENCAO: "Em manutenção" };
const CLASSE_STATUS = { DISPONIVEL: "", ALUGADO: "alerta", EM_MANUTENCAO: "ruim" };

async function carregarOpcoes() {
  const [categorias, filiais] = await Promise.all([
    apiGet("/categorias?size=100"),
    apiGet("/filiais?size=100"),
  ]);
  form.categoriaId.innerHTML = `<option value="">Selecione…</option>` + categorias.conteudo
    .map((c) => `<option value="${c.id}">${escapar(c.nome)} — ${formatarMoeda(c.valorDiaria)}/dia</option>`).join("");
  form.filialId.innerHTML = `<option value="">Selecione…</option>` + filiais.conteudo
    .map((f) => `<option value="${f.id}">${escapar(f.nome)} (${escapar(f.cidade)})</option>`).join("");
}

async function listar(pagina = paginaAtual) {
  try {
    const dados = await apiGet(`/veiculos?page=${pagina}&size=10&sort=placa`);
    paginaAtual = dados.pagina;
    linhas.innerHTML = dados.conteudo.length ? dados.conteudo.map((v) => `
      <tr>
        <td><strong>${escapar(v.placa)}</strong></td>
        <td>${escapar(v.marca)} ${escapar(v.modelo)} <span class="num" style="color:var(--suave)">${v.ano} · ${v.quilometragem.toLocaleString("pt-BR")} km</span></td>
        <td>${escapar(v.categoria.nome)}</td>
        <td>${escapar(v.filial.nome)}</td>
        <td><span class="etiqueta ${CLASSE_STATUS[v.status]}">${ROTULO_STATUS[v.status]}</span></td>
        <td class="acoes">
          <button class="link" data-editar="${v.id}">Editar</button>
          <button class="link perigo" data-remover="${v.id}" data-placa="${escapar(v.placa)}">Excluir</button>
        </td>
      </tr>`).join("") : `<tr><td colspan="6" class="vazio">Nenhum veículo cadastrado.</td></tr>`;
    rodapePaginacao(document.getElementById("paginacao"), dados, listar);
  } catch (e) {
    linhas.innerHTML = `<tr><td colspan="6" class="vazio">${escapar(e.message)}</td></tr>`;
  }
}

function limpar() {
  form.reset();
  form.codigo.value = "";
  limparErros(form);
  document.getElementById("tituloForm").textContent = "Novo veículo";
  document.getElementById("btnSalvar").textContent = "Cadastrar";
}

async function editar(id) {
  try {
    const v = await apiGet(`/veiculos/${id}`);
    limpar();
    form.codigo.value = v.id;
    form.placa.value = v.placa;
    form.marca.value = v.marca;
    form.modelo.value = v.modelo;
    form.ano.value = v.ano;
    form.quilometragem.value = v.quilometragem;
    form.categoriaId.value = v.categoria.id;
    form.filialId.value = v.filial.id;
    form.status.value = v.status === "ALUGADO" ? "DISPONIVEL" : v.status;
    form.status.disabled = v.status === "ALUGADO";
    document.getElementById("tituloForm").textContent = `Editando ${v.placa}`;
    document.getElementById("btnSalvar").textContent = "Salvar alterações";
    form.placa.focus();
  } catch (e) {
    tratarErro(e);
  }
}

async function remover(id, placa) {
  if (!confirm(`Excluir o veículo ${placa}?`)) return;
  try {
    await apiDelete(`/veiculos/${id}`);
    avisar(`Veículo ${placa} excluído.`);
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
    placa: d.placa, marca: d.marca, modelo: d.modelo,
    ano: d.ano && Number(d.ano), quilometragem: d.quilometragem && Number(d.quilometragem),
    categoriaId: d.categoriaId && Number(d.categoriaId), filialId: d.filialId && Number(d.filialId),
    status: form.status.disabled ? null : d.status,
  };
  try {
    const salvo = d.codigo ? await apiPut(`/veiculos/${d.codigo}`, corpo) : await apiPost("/veiculos", corpo);
    avisar(d.codigo ? `Veículo ${salvo.placa} atualizado.` : `Veículo ${salvo.placa} cadastrado.`);
    limpar();
    listar(d.codigo ? paginaAtual : 0);
  } catch (e) {
    tratarErro(e, form);
  }
});

document.getElementById("btnCancelar").addEventListener("click", limpar);
linhas.addEventListener("click", (ev) => {
  const b = ev.target.closest("button");
  if (!b) return;
  if (b.dataset.editar) editar(b.dataset.editar);
  if (b.dataset.remover) remover(b.dataset.remover, b.dataset.placa);
});

carregarOpcoes().catch(tratarErro).finally(() => listar(0));
