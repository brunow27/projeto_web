montarTopo("usuarios.html");

const formUsuario = document.getElementById("formUsuario");
const linhasUsuarios = document.getElementById("linhas");

async function carregarUsuarios() {
  try {
    const usuarios = await apiGet("/usuarios");
    linhasUsuarios.innerHTML = usuarios.length ? usuarios.map((u) =>
      "<tr>" +
      "<td>" + escapar(u.nome || "—") + "</td>" +
      "<td>" + escapar(u.email) + "</td>" +
      "<td>" + escapar(u.perfil) + "</td>" +
      '<td><span class="etiqueta ' + (u.ativo ? "" : "ruim") + '">' + (u.ativo ? "Ativo" : "Inativo") + "</span></td>" +
      '<td class="acoes">' +
      '<button class="link" data-editar="' + u.id + '">Editar</button>' +
      '<button class="link" data-status="' + u.id + '" data-ativo="' + u.ativo + '">' + (u.ativo ? "Desativar" : "Ativar") + "</button>" +
      "</td></tr>"
    ).join("") : '<tr><td colspan="5" class="vazio">Nenhum usuário cadastrado.</td></tr>';
  } catch (erro) { tratarErro(erro); }
}

function limparForm() {
  formUsuario.reset();
  formUsuario.elements.namedItem("id").value = "";
  document.getElementById("tituloForm").textContent = "Novo usuário";
  document.getElementById("btnSalvar").textContent = "Cadastrar";
  formUsuario.elements.namedItem("senha").required = true;
}

formUsuario.addEventListener("submit", async (event) => {
  event.preventDefault();
  const d = lerFormulario(formUsuario);
  const corpo = { nome: d.nome, email: d.email, senha: d.senha || null, perfil: d.perfil };
  try {
    if (d.id) await apiPut("/usuarios/" + d.id, corpo);
    else await apiPost("/usuarios", corpo);
    avisar(d.id ? "Usuário atualizado." : "Usuário cadastrado.");
    limparForm();
    carregarUsuarios();
  } catch (erro) { tratarErro(erro, formUsuario); }
});

document.getElementById("btnLimpar").addEventListener("click", limparForm);
linhasUsuarios.addEventListener("click", async (event) => {
  const botao = event.target.closest("button");
  if (!botao) return;
  try {
    if (botao.dataset.editar) {
      const u = await apiGet("/usuarios/" + botao.dataset.editar);
      formUsuario.elements.namedItem("id").value = u.id;
      formUsuario.elements.namedItem("nome").value = u.nome || "";
      formUsuario.elements.namedItem("email").value = u.email;
      formUsuario.elements.namedItem("perfil").value = u.perfil;
      formUsuario.elements.namedItem("senha").value = "";
      formUsuario.elements.namedItem("senha").required = false;
      document.getElementById("tituloForm").textContent = "Editar usuário";
      document.getElementById("btnSalvar").textContent = "Salvar alterações";
    }
    if (botao.dataset.status) {
      await apiPatch("/usuarios/" + botao.dataset.status + "/status", { ativo: botao.dataset.ativo !== "true" });
      avisar("Status atualizado.");
      carregarUsuarios();
    }
  } catch (erro) { tratarErro(erro); }
});

carregarUsuarios();
