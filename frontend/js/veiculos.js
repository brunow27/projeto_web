montarTopo("veiculos.html");

const perfilAtual = usuarioAtual();
const equipeAtual = perfilAtual && ["ADMIN", "ATENDENTE"].includes(perfilAtual.perfil);

const form = document.getElementById("form");
const modal = document.getElementById("modal");
const cards = document.getElementById("cards");
const filtroCategoria = document.getElementById("filtroCategoria");
const filtroFilial = document.getElementById("filtroFilial");
let veiculos = [];
const inputFoto = document.getElementById("foto");
const preview = document.getElementById("preview");
const btnRemoverFoto = document.getElementById("btnRemoverFoto");
let fotoAtualUrl = null;   // foto já salva na API (edição)
let removerFoto = false;   // usuário pediu para tirar a foto

function mostrarPreview(url) {
  preview.innerHTML = url ? `<img src="${url}" alt="">` : "<span>Sem foto</span>";
  btnRemoverFoto.hidden = !url;
}

inputFoto.addEventListener("change", () => {
  const arquivo = inputFoto.files[0];
  if (!arquivo) return mostrarPreview(removerFoto ? null : fotoAtualUrl);
  if (arquivo.size > 5 * 1024 * 1024) {
    document.getElementById("erroGeral").textContent = "A foto deve ter no máximo 5 MB.";
    inputFoto.value = "";
    return;
  }
  document.getElementById("erroGeral").textContent = "";
  removerFoto = false;
  mostrarPreview(URL.createObjectURL(arquivo));
});

btnRemoverFoto.addEventListener("click", () => {
  inputFoto.value = "";
  removerFoto = Boolean(fotoAtualUrl);
  mostrarPreview(null);
});

const ROTULO_STATUS = { DISPONIVEL: "Disponível", ALUGADO: "Alugado", EM_MANUTENCAO: "Em manutenção" };
const CLASSE_STATUS = { DISPONIVEL: "", ALUGADO: "alerta", EM_MANUTENCAO: "ruim" };
const CORES = ["#c9ced6", "#e8eaed", "#8c96a3", "#2f5d8a", "#9b2c2c", "#3d6b4f", "#d9a441", "#4a4f57"];

/** Ilustração própria de um carro, com cor derivada da placa. */
function desenhoCarro(v) {
  const soma = [...v.placa].reduce((s, c) => s + c.charCodeAt(0), 0);
  const cor = CORES[soma % CORES.length];
  const suv = /suv|utilit|pick/i.test(v.categoria.nome);
  const teto = suv ? "M58 48 L78 24 H150 L178 48 Z" : "M62 50 L86 28 H146 L176 50 Z";
  return `
  <svg class="carro" viewBox="0 0 240 115" aria-hidden="true">
    <ellipse cx="120" cy="102" rx="104" ry="7" fill="#000" opacity=".08"/>
    <path d="M20 84 Q18 60 44 54 L${suv ? 56 : 62} ${suv ? 46 : 50} H${suv ? 182 : 178} L210 60 Q224 64 222 84 Z" fill="${cor}"/>
    <path d="${teto}" fill="${cor}"/>
    <path d="${suv ? "M68 46 L82 30 H112 V46 Z" : "M72 48 L89 32 H114 V48 Z"}" fill="#cfe3ee" opacity=".9"/>
    <path d="${suv ? "M118 46 V30 H147 L168 46 Z" : "M120 48 V32 H144 L164 48 Z"}" fill="#cfe3ee" opacity=".9"/>
    <rect x="20" y="70" width="202" height="4" fill="#000" opacity=".08"/>
    <rect x="206" y="64" width="12" height="6" rx="2" fill="#f5d77a"/>
    <rect x="22" y="64" width="9" height="6" rx="2" fill="#c0392b"/>
    <g fill="#23272e"><circle cx="64" cy="86" r="15"/><circle cx="180" cy="86" r="15"/></g>
    <g fill="#b8bec7"><circle cx="64" cy="86" r="7"/><circle cx="180" cy="86" r="7"/></g>
  </svg>`;
}

async function carregarOpcoes() {
  const [categorias, filiais] = await Promise.all([apiGet("/categorias?size=100"), apiGet("/filiais?size=100")]);
  const optCat = categorias.conteudo.map((c) => `<option value="${c.id}">${escapar(c.nome)}</option>`).join("");
  const optFil = filiais.conteudo.map((f) => `<option value="${f.id}">${escapar(f.nome)} (${escapar(f.cidade)})</option>`).join("");
  filtroCategoria.innerHTML = `<option value="">Todas</option>` + optCat;
  filtroFilial.innerHTML = `<option value="">Todas as filiais</option>` + optFil;
  form.categoriaId.innerHTML = `<option value="">Selecione…</option>` + categorias.conteudo
    .map((c) => `<option value="${c.id}">${escapar(c.nome)} — ${formatarMoeda(c.valorDiaria)}/dia</option>`).join("");
  form.filialId.innerHTML = `<option value="">Selecione…</option>` + optFil;
}

async function carregar() {
  try {
    const dados = await apiGet("/veiculos?size=200&sort=placa");
    veiculos = dados.conteudo.sort((a, b) =>
      a.categoria.valorDiaria - b.categoria.valorDiaria || a.modelo.localeCompare(b.modelo));
    desenhar();
  } catch (e) {
    cards.innerHTML = `<div class="vazio-cards">${escapar(e.message)}</div>`;
  }
}

function desenhar() {
  const cat = filtroCategoria.value;
  const fil = filtroFilial.value;
  const lista = veiculos.filter((v) =>
    (!cat || String(v.categoria.id) === cat) && (!fil || String(v.filial.id) === fil));
  if (!lista.length) {
    cards.innerHTML = `<div class="vazio-cards">Nenhum veículo encontrado com esses filtros.</div>`;
    return;
  }
  cards.innerHTML = lista.map((v) => `
    <article class="card-veiculo ${v.status !== "DISPONIVEL" ? "inativo" : ""}">
      <span class="placa">${escapar(v.placa)}</span>
      <h3>${escapar(v.marca)} ${escapar(v.modelo)}</h3>
      <div class="grupo">Categoria ${escapar(v.categoria.nome)}</div>
      ${v.imagemUrl
        ? `<div class="foto"><img src="${API_URL}${v.imagemUrl}" alt="${escapar(v.marca)} ${escapar(v.modelo)}" loading="lazy"></div>`
        : desenhoCarro(v)}
      <div class="specs">
        <span>📅 ${v.ano}</span>
        <span>🛣️ ${v.quilometragem.toLocaleString("pt-BR")} km</span>
        <span>📍 ${escapar(v.filial.nome)}</span>
      </div>
      <span class="etiqueta ${CLASSE_STATUS[v.status]}" style="margin-bottom:10px">${ROTULO_STATUS[v.status]}</span>
      <div class="preco">a partir de <strong>${formatarMoeda(v.categoria.valorDiaria)}</strong>/dia</div>
      ${equipeAtual ? `<div class="botoes">
        <button class="primario" data-editar="${v.id}">EDITAR VEÍCULO</button>
        <div class="acoes-sec">
          <button class="link perigo" data-remover="${v.id}" data-placa="${escapar(v.placa)}">Excluir</button>
        </div>
      </div>` : ""}
      <div class="rodape">Caução ${formatarMoeda(v.categoria.caucao)} · multa por atraso ${formatarMoeda(v.categoria.valorMultaDia)}/dia</div>
    </article>`).join("");
}

function abrirNovo() {
  form.reset();
  form.codigo.value = "";
  form.status.disabled = false;
  fotoAtualUrl = null;
  removerFoto = false;
  mostrarPreview(null);
  limparErros(form);
  document.getElementById("erroGeral").textContent = "";
  document.getElementById("tituloForm").textContent = "Novo veículo";
  document.getElementById("btnSalvar").textContent = "Cadastrar";
  if (filtroCategoria.value) form.categoriaId.value = filtroCategoria.value;
  if (filtroFilial.value) form.filialId.value = filtroFilial.value;
  modal.showModal();
  form.placa.focus();
}

async function editar(id) {
  try {
    const v = await apiGet(`/veiculos/${id}`);
    abrirNovo();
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
    fotoAtualUrl = v.imagemUrl ? API_URL + v.imagemUrl : null;
    mostrarPreview(fotoAtualUrl);
    document.getElementById("tituloForm").textContent = `Editando ${v.marca} ${v.modelo} (${v.placa})`;
    document.getElementById("btnSalvar").textContent = "Salvar alterações";
  } catch (e) {
    tratarErro(e);
  }
}

async function remover(id, placa) {
  if (!confirm(`Excluir o veículo ${placa}?`)) return;
  try {
    await apiDelete(`/veiculos/${id}`);
    avisar(`Veículo ${placa} excluído.`);
    carregar();
  } catch (e) {
    tratarErro(e);
  }
}

form.addEventListener("submit", async (ev) => {
  ev.preventDefault();
  limparErros(form);
  document.getElementById("erroGeral").textContent = "";
  const d = lerFormulario(form);
  const corpo = {
    placa: d.placa, marca: d.marca, modelo: d.modelo,
    ano: d.ano && Number(d.ano), quilometragem: d.quilometragem && Number(d.quilometragem),
    categoriaId: d.categoriaId && Number(d.categoriaId), filialId: d.filialId && Number(d.filialId),
    status: form.status.disabled ? null : d.status,
  };
  try {
    const salvo = d.codigo ? await apiPut(`/veiculos/${d.codigo}`, corpo) : await apiPost("/veiculos", corpo);
    form.codigo.value = salvo.id; // se a foto falhar, um novo envio vira edição (não duplica o veículo)
    if (inputFoto.files[0]) {
      const dadosFoto = new FormData();
      dadosFoto.append("arquivo", inputFoto.files[0]);
      await api("PUT", `/veiculos/${salvo.id}/imagem`, dadosFoto);
    } else if (removerFoto) {
      await apiDelete(`/veiculos/${salvo.id}/imagem`);
    }
    avisar(d.codigo ? `Veículo ${salvo.placa} atualizado.` : `Veículo ${salvo.placa} cadastrado.`);
    modal.close();
    carregar();
  } catch (e) {
    tratarErro(e, form);
    document.getElementById("erroGeral").textContent = e.message;
  }
});

document.getElementById("btnNovo").addEventListener("click", abrirNovo);
document.getElementById("btnFechar").addEventListener("click", () => modal.close());
filtroCategoria.addEventListener("change", desenhar);
filtroFilial.addEventListener("change", desenhar);
cards.addEventListener("click", (ev) => {
  const b = ev.target.closest("button");
  if (!b) return;
  if (b.dataset.editar) editar(b.dataset.editar);
  if (b.dataset.remover) remover(b.dataset.remover, b.dataset.placa);
});

document.getElementById("btnNovo").hidden = !equipeAtual;
carregarOpcoes().catch(tratarErro).finally(carregar);
