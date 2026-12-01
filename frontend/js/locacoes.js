montarTopo("locacoes.html");

const usuario = usuarioAtual();
const equipe = usuario && ["ADMIN", "ATENDENTE"].includes(usuario.perfil);
const formLocacao = document.getElementById("formLocacao");
const linhasLocacoes = document.getElementById("linhasLocacoes");

function dataHoraLocal(data) {
  const p = (n) => String(n).padStart(2, "0");
  return data.getFullYear() + "-" + p(data.getMonth() + 1) + "-" + p(data.getDate())
    + "T" + p(data.getHours()) + ":" + p(data.getMinutes());
}

function exibirDataHora(value) {
  return value ? new Date(value).toLocaleString("pt-BR") : "—";
}

async function carregarOpcoes() {
  const [veiculos, filiais] = await Promise.all([
    apiGet("/veiculos?size=100"), apiGet("/filiais?size=100")
  ]);
  const opVeiculos = '<option value="">Selecione…</option>' + veiculos.conteudo
    .filter(v => v.status !== "ALUGADO")
    .map(v => `<option value="${v.id}">${escapar(v.marca)} ${escapar(v.modelo)} — ${escapar(v.placa)} · ${formatarMoeda(v.categoria.valorDiaria)}/dia</option>`).join("");
  document.getElementById("veiculoId").innerHTML = opVeiculos;
  document.getElementById("veiculoIdCliente").innerHTML = opVeiculos;
  const opFiliais = '<option value="">Selecione…</option>' + filiais.conteudo
    .map(f => `<option value="${f.id}">${escapar(f.nome)} — ${escapar(f.cidade)}</option>`).join("");
  document.getElementById("filialRetiradaId").innerHTML = opFiliais;
  document.getElementById("filialDevolucaoId").innerHTML = '<option value="">Mesma da retirada</option>' + opFiliais;
  document.getElementById("filialRetiradaCliente").innerHTML = opFiliais;
  if (equipe) {
    const clientes = await apiGet("/clientes?size=100");
    document.getElementById("clienteId").innerHTML = '<option value="">Selecione…</option>' +
      clientes.conteudo.map(c => `<option value="${c.id}">${escapar(c.nome)} — ${escapar(c.cpf)}</option>`).join("");
  }
  document.getElementById("campoCliente").hidden = !equipe;
  document.getElementById("campoVeiculoCliente").hidden = equipe;
  document.getElementById("campoFiliaisEquipe").hidden = !equipe;
  document.getElementById("clienteId").required = equipe;
  document.getElementById("veiculoId").required = equipe;
  document.getElementById("veiculoIdCliente").required = !equipe;
  document.getElementById("filialRetiradaId").required = equipe;
  document.getElementById("filialRetiradaCliente").required = !equipe;
  if (!equipe) {
    document.getElementById("campoVeiculoCliente").hidden = false;
  }
}

async function carregarLocacoes() {
  try {
    const status = document.getElementById("filtroStatus").value;
    const params = new URLSearchParams({ size: "100", page: "0" });
    if (status) params.set("status", status);
    const pagina = await apiGet("/locacoes?" + params);
    linhasLocacoes.innerHTML = pagina.conteudo.length ? pagina.conteudo.map(l => {
      const acoes = [];
      if (l.status === "RESERVADA") {
        acoes.push(`<button class="link" data-cancelar="${l.id}">Cancelar</button>`);
        if (equipe) acoes.push(`<button class="link" data-retirada="${l.id}">Registrar retirada</button>`);
      }
      if (l.status === "ATIVA" && equipe) acoes.push(`<button class="link" data-devolucao="${l.id}">Registrar devolução</button>`);
      acoes.push(`<button class="link" data-pagamentos="${l.id}">Pagamentos</button>`);
      if (equipe && l.status !== "CANCELADA") acoes.push(`<button class="link" data-novo-pagamento="${l.id}">Receber</button>`);
      return `
        <tr>
          <td>${escapar(l.clienteNome)}</td>
          <td>${escapar(l.veiculoDescricao)}<br><small>${escapar(l.placa)}</small></td>
          <td><small>${exibirDataHora(l.retiradaPrevista)}<br>até ${exibirDataHora(l.devolucaoPrevista)}</small></td>
          <td><span class="etiqueta ${l.status === "CANCELADA" ? "ruim" : l.status === "ATIVA" ? "alerta" : ""}">${l.status}</span></td>
          <td>${formatarMoeda(l.valorTotal)}</td>
          <td class="acoes">${acoes.join(" ")}</td>
        </tr>`;
    }).join("") : '<tr><td colspan="6" class="vazio">Nenhuma locação encontrada.</td></tr>';
  } catch (erro) { tratarErro(erro); }
}

formLocacao.addEventListener("submit", async (event) => {
  event.preventDefault();
  const d = lerFormulario(formLocacao);
  const veiculoId = equipe ? d.veiculoId : document.getElementById("veiculoIdCliente").value;
  const filialRetiradaId = equipe ? d.filialRetiradaId : document.getElementById("filialRetiradaCliente").value;
  const filialDevolucaoId = equipe ? d.filialDevolucaoId : filialRetiradaId;
  try {
    await apiPost("/locacoes", {
      clienteId: equipe && d.clienteId ? Number(d.clienteId) : null,
      veiculoId: Number(veiculoId),
      filialRetiradaId: Number(filialRetiradaId),
      filialDevolucaoId: filialDevolucaoId ? Number(filialDevolucaoId) : null,
      retiradaPrevista: d.retiradaPrevista + ":00",
      devolucaoPrevista: d.devolucaoPrevista + ":00",
      opcionais: []
    });
    avisar("Reserva criada com sucesso.");
    carregarLocacoes();
  } catch (erro) { tratarErro(erro, formLocacao); }
});

linhasLocacoes.addEventListener("click", async (event) => {
  const botao = event.target.closest("button");
  if (!botao) return;
  const id = botao.dataset.cancelar || botao.dataset.retirada || botao.dataset.devolucao
    || botao.dataset.pagamentos || botao.dataset.novoPagamento;
  if (!id) return;
  try {
    if (botao.dataset.cancelar) {
      const motivo = prompt("Informe o motivo do cancelamento:");
      if (motivo) {
        await apiPatch(`/locacoes/${id}/cancelamento`, { motivo });
        avisar("Reserva cancelada.");
      }
    }
    if (botao.dataset.retirada) {
      const informadoKm = prompt("Quilometragem atual do veículo:");
      const km = informadoKm == null ? NaN : Number(informadoKm);
      if (Number.isFinite(km) && km >= 0) {
        await apiPatch(`/locacoes/${id}/retirada`, { kmInicial: km });
        avisar("Retirada registrada.");
      }
    }
    if (botao.dataset.devolucao) {
      const informadoKm = prompt("Quilometragem na devolução:");
      const km = informadoKm == null ? NaN : Number(informadoKm);
      if (Number.isFinite(km) && km >= 0) {
        await apiPatch(`/locacoes/${id}/devolucao`, { kmFinal: km });
        avisar("Devolução registrada.");
      }
    }
    if (botao.dataset.pagamentos) {
      const pagamentos = await apiGet(`/locacoes/${id}/pagamentos`);
      alert(pagamentos.length ? pagamentos.map(p => `${p.dataPagamento} · ${formatarMoeda(p.valor)} · ${p.forma} · ${p.tipo}`).join("\n") : "Nenhum pagamento registrado.");
    }
    if (botao.dataset.novoPagamento) {
      const informado = prompt("Valor recebido (ex.: 100.00):");
      const valor = informado == null ? NaN : Number(informado.replace(",", "."));
      if (Number.isFinite(valor) && valor > 0) {
        const formaInformada = prompt("Forma: PIX, CARTAO ou DINHEIRO", "PIX");
        const tipoInformado = prompt("Tipo: SINAL, SALDO ou MULTA", "SINAL");
        const forma = (formaInformada || "").toUpperCase();
        const tipo = (tipoInformado || "").toUpperCase();
        if (["PIX", "CARTAO", "DINHEIRO"].includes(forma)
            && ["SINAL", "SALDO", "MULTA"].includes(tipo)) {
          await apiPost(`/locacoes/${id}/pagamentos`, { valor, forma, tipo });
          avisar("Pagamento registrado.");
        }
      }
    }
    carregarLocacoes();
  } catch (erro) { tratarErro(erro); }
});

document.getElementById("btnAtualizar").addEventListener("click", carregarLocacoes);
document.getElementById("filtroStatus").addEventListener("change", carregarLocacoes);

const inicio = new Date();
inicio.setDate(inicio.getDate() + 1);
inicio.setHours(10, 0, 0, 0);
const fim = new Date(inicio);
fim.setDate(fim.getDate() + 3);
document.getElementById("retiradaPrevista").value = dataHoraLocal(inicio);
document.getElementById("devolucaoPrevista").value = dataHoraLocal(fim);

carregarOpcoes().then(carregarLocacoes).catch(tratarErro);
