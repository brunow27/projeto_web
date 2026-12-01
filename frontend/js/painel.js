montarTopo("index.html");

const formBusca = document.getElementById("formBusca");
const linhas = document.getElementById("linhas");

function paraInput(data) {
  const p = (n) => String(n).padStart(2, "0");
  return `${data.getFullYear()}-${p(data.getMonth() + 1)}-${p(data.getDate())}T${p(data.getHours())}:${p(data.getMinutes())}`;
}

async function carregarIndicadores() {
  const total = async (caminho) => (await apiGet(caminho + "?size=1")).totalElementos;
  try {
    const perfil = usuarioAtual();
    const equipe = perfil && ["ADMIN", "ATENDENTE"].includes(perfil.perfil);
    const [v, cat, f] = await Promise.all(["/veiculos", "/categorias", "/filiais"].map(total));
    document.getElementById("qVeiculos").textContent = v;
    document.getElementById("qCategorias").textContent = cat;
    document.getElementById("qFiliais").textContent = f;
    if (equipe) document.getElementById("qClientes").textContent = await total("/clientes");
    else document.getElementById("qClientes").closest(".cartao").hidden = true;
  } catch (e) {
    tratarErro(e);
  }
}

async function carregarFiltros() {
  const [categorias, filiais] = await Promise.all([apiGet("/categorias?size=100"), apiGet("/filiais?size=100")]);
  formBusca.categoriaId.innerHTML = `<option value="">Todas</option>` +
    categorias.conteudo.map((c) => `<option value="${c.id}">${escapar(c.nome)}</option>`).join("");
  formBusca.filialId.innerHTML = `<option value="">Todas</option>` +
    filiais.conteudo.map((f) => `<option value="${f.id}">${escapar(f.nome)}</option>`).join("");
}

formBusca.addEventListener("submit", async (ev) => {
  ev.preventDefault();
  const d = lerFormulario(formBusca);
  if (!d.inicio || !d.fim) {
    avisar("Informe a data de retirada e de devolução.", "erro");
    return;
  }
  const params = new URLSearchParams({ inicio: d.inicio + ":00", fim: d.fim + ":00", size: 50 });
  if (d.filialId) params.set("filialId", d.filialId);
  if (d.categoriaId) params.set("categoriaId", d.categoriaId);
  try {
    const dados = await apiGet("/veiculos/disponiveis?" + params);
    linhas.innerHTML = dados.conteudo.length ? dados.conteudo.map((v) => `
      <tr>
        <td><strong>${escapar(v.placa)}</strong></td>
        <td>${escapar(v.marca)} ${escapar(v.modelo)} (${v.ano})</td>
        <td>${escapar(v.categoria.nome)}</td>
        <td>${escapar(v.filial.nome)}</td>
        <td class="num">${formatarMoeda(v.categoria.valorDiaria)}</td>
      </tr>`).join("") : `<tr><td colspan="5" class="vazio">Nenhum veículo livre nesse período.</td></tr>`;
  } catch (e) {
    tratarErro(e);
  }
});

const amanha = new Date();
amanha.setDate(amanha.getDate() + 1);
amanha.setHours(10, 0, 0, 0);
const depois = new Date(amanha);
depois.setDate(depois.getDate() + 3);
formBusca.inicio.value = paraInput(amanha);
formBusca.fim.value = paraInput(depois);

carregarIndicadores();
carregarFiltros().catch(tratarErro);
