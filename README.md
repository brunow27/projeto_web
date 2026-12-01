# LocaFácil — Sistema de Gestão de Aluguel de Veículos

Projeto Final da disciplina **Programação Web** (foco em Backend) — Centro Universitário Católica de Santa Catarina.
API REST em **Java + Spring Boot** para controlar frota, clientes, reservas, locações e pagamentos de uma locadora de carros.

> **Arquitetura escolhida (entrega final): Opção A — API RESTful + Front-End separado.**
> Back-end Spring Boot em `src/` · documentação Swagger em `/swagger-ui.html` · front-end HTML/CSS/JS nativo em `frontend/`.

## Status da entrega

**Projeto final implementado e validado.** As Etapas 1 e 2 foram concluídas conforme o escopo definido para a Opção A.

- [x] Documento de concepção, requisitos, diagrama UML, dicionário de dados e matriz de rastreabilidade.
- [x] 11 entidades JPA e 11 repositórios Spring Data JPA.
- [x] API REST em Spring Boot com separação Controller / Service / Repository / Entity / DTO.
- [x] Front-end separado com sete telas: login/cadastro, painel, veículos, clientes, cadastros, locações e usuários.
- [x] Requisitos funcionais RF01–RF15 implementados: autenticação, usuários, cadastros, disponibilidade, reservas, retirada, devolução, cancelamento, pagamentos, manutenções e histórico.
- [x] Segurança com JWT, senhas BCrypt e autorização por perfil (`ADMIN`, `ATENDENTE` e `CLIENTE`).
- [x] Documentação OpenAPI/Swagger.
- [x] CRUDs e fluxo de locação integrados à API.
- [x] Testes automatizados: **62 testes aprovados, 0 falhas e 0 erros** no GitHub Actions.
- [x] Testes manuais locais dos fluxos de login, criação de veículo e reserva.

> A execução padrão usa H2 em memória para facilitar a demonstração local. Para manter os dados entre reinicializações ou hospedar o sistema, configure PostgreSQL conforme as instruções abaixo.

## Equipe

| Integrante | Papel | Responsabilidade |
| --- | --- | --- |
| BRUNO ROVANI MARCELINO | Autenticação e segurança | Login, usuários, JWT, permissões e configuração de segurança. |
| BRUNO SCHIMIGUEL | Cadastro e gerenciamento da frota | Veículos, categorias, filiais e opcionais. |
| RENAN GABRIEL PIECHONTCOSKI | Clientes e reservas | Clientes, habilitações, criação e cancelamento de reservas. |
| GABRIEL HOEFT TISSI | Gestão de locações e pagamentos | Retirada, devolução, cálculo de valores, pagamentos e manutenções. |

> Líder do grupo (responsável pelo envio): BRUNO ROVANI MARCELINO.

## Sumário

1. [Visão geral](#1-visão-geral)
2. [Tecnologias](#2-tecnologias)
3. [Requisitos funcionais](#3-requisitos-funcionais)
4. [Requisitos não funcionais](#4-requisitos-não-funcionais)
5. [Modelo de dados e diagrama de classes](#5-modelo-de-dados-e-diagrama-de-classes)
6. [Dicionário de dados](#6-dicionário-de-dados)
7. [Matriz de rastreabilidade (RF × endpoints × entidades)](#7-matriz-de-rastreabilidade)
8. [Regras de negócio](#8-regras-de-negócio)
9. [Estrutura do projeto](#9-estrutura-do-projeto)
10. [Como executar](#10-como-executar)
11. [Cronograma e escopo das etapas](#11-cronograma-e-escopo-das-etapas)

---

## 1. Visão geral

### 1.1 Problema e justificativa

Locadoras de pequeno e médio porte ainda controlam reservas e frota em planilhas e mensagens, o que gera conflito de agenda (o mesmo carro reservado duas vezes), cobrança errada de diárias e multas, e falta de histórico por cliente e por veículo.

O LocaFácil centraliza esses dados em uma base única e aplica as regras de negócio de forma automática: bloqueia reservas sobrepostas, valida a CNH do condutor, calcula o valor da locação e registra pagamentos.

### 1.2 Público-alvo

Atendentes e gerentes de locadoras (uso interno), administradores do sistema e clientes pessoa física que reservam veículos.

### 1.3 Objetivos

- Manter o cadastro de clientes, habilitações, veículos, categorias e filiais.
- Garantir a disponibilidade correta dos veículos por período (reservas, locações ativas e manutenções).
- Calcular o valor total (diárias, opcionais e multa por atraso) e controlar pagamentos.
- Expor uma API REST documentada e protegida, com perfis `ADMIN`, `ATENDENTE` e `CLIENTE`.
- Persistir com JPA/Hibernate, com mais de 5 entidades e relacionamentos 1:1, 1:N e N:M.

## 2. Tecnologias

| Camada | Tecnologia |
| --- | --- |
| Linguagem | Java 17+ (compilado para 17; testado com 21 e 25) |
| Framework | Spring Boot 3.x (Web, Data JPA, Validation, Security) |
| Persistência | JPA / Hibernate, Spring Data JPA (`JpaRepository`) |
| Banco de dados | H2 em memória (padrão local e testes) · PostgreSQL (perfil opcional para persistência) |
| Autenticação | JWT (stateless), senhas com BCrypt |
| Documentação da API | OpenAPI / Swagger (springdoc) |
| Testes | JUnit 5, Mockito, `@DataJpaTest` |
| Build | Maven |

## 3. Requisitos funcionais

| Código | Requisito | Descrição | Perfil |
| --- | --- | --- | --- |
| RF01 | Autenticação de usuários | Login com e-mail e senha, retorna token JWT com expiração. Todas as rotas, exceto login e cadastro de cliente, exigem token. | Todos |
| RF02 | Gerenciamento de usuários | CRUD de usuários, desativação e troca de perfil. E-mail único e senha com hash. | ADMIN |
| RF03 | Cadastro de clientes e habilitação | CRUD de clientes (nome, CPF único, telefone, endereço), cada um com uma habilitação (CNH, categoria, validade). Autocadastro permitido. | ADMIN, ATENDENTE, CLIENTE |
| RF04 | Gerenciamento de categorias | CRUD de categorias (Econômico, SUV, Executivo) com diária, multa por dia de atraso e caução. | ADMIN |
| RF05 | Gerenciamento de filiais | CRUD de filiais. Não pode remover filial com veículos ou locações associados. | ADMIN |
| RF06 | Gerenciamento de veículos | CRUD de veículos (placa única, marca, modelo, ano, quilometragem, status) ligados a uma categoria e a uma filial. | ADMIN, ATENDENTE |
| RF07 | Consulta de disponibilidade | Lista paginada de veículos disponíveis em um período, com filtros por filial, categoria e preço. | Todos |
| RF08 | Gerenciamento de opcionais | CRUD de opcionais (GPS, cadeirinha, seguro adicional) com valor por dia. | ADMIN |
| RF09 | Criação de reserva | Cria locação `RESERVADA` validando disponibilidade e CNH, com opcionais e valor previsto. | ADMIN, ATENDENTE, CLIENTE |
| RF10 | Retirada do veículo | Registra km inicial e data/hora real; locação vira `ATIVA` e veículo `ALUGADO`. | ADMIN, ATENDENTE |
| RF11 | Devolução do veículo | Registra km final e data/hora real, calcula multa por atraso e valor final; locação vira `FINALIZADA`. | ADMIN, ATENDENTE |
| RF12 | Cancelamento de reserva | Cancela locação ainda `RESERVADA`, com motivo, liberando o período. | ADMIN, ATENDENTE, CLIENTE |
| RF13 | Registro de pagamentos | Registra sinal, saldo ou multa (PIX, cartão, dinheiro) e informa o saldo devedor. | ADMIN, ATENDENTE |
| RF14 | Gerenciamento de manutenções | Registra manutenções com período, tipo e custo; veículo fica indisponível no período. | ADMIN, ATENDENTE |
| RF15 | Histórico e consultas | Lista locações por cliente, veículo, filial, status e período; histórico de veículo. Cliente vê só as próprias. | ADMIN, ATENDENTE, CLIENTE |

## 4. Requisitos não funcionais

| Código | Categoria | Requisito |
| --- | --- | --- |
| RNF01 | Tecnologia | Java 17, Spring Boot 3.x, Maven, código versionado em Git. |
| RNF02 | Arquitetura | Camadas `controller`, `service`, `repository`, `entity`, `dto`. Entidades JPA não são expostas na API (uso de DTOs). |
| RNF03 | Banco de dados | JPA/Hibernate; H2 no perfil padrão e PostgreSQL no perfil `postgres`; chaves primárias/estrangeiras e unicidade (CPF, placa, e-mail). |
| RNF04 | Banco de dados | Operações multi-tabela em uma única transação (`@Transactional`); `BigDecimal` para dinheiro; `LocalDate`/`LocalDateTime` para datas. |
| RNF05 | Segurança | JWT stateless com autorização por perfil; 401 sem token, 403 sem permissão. |
| RNF06 | Segurança | Senhas com BCrypt; segredos (chave JWT, credenciais do banco) via variáveis de ambiente. |
| RNF07 | Validação | Bean Validation com resposta 400 por campo; `@RestControllerAdvice` global com corpo de erro padronizado. |
| RNF08 | REST | Recursos no plural (`/clientes`, `/veiculos`, `/locacoes`), verbos HTTP corretos, JSON e status 200/201/204/400/401/403/404/409. |
| RNF09 | Desempenho | Listagens paginadas (`Pageable`); `JOIN FETCH`/`@EntityGraph` para evitar N+1; leitura simples em até 500 ms com 10 mil veículos. |
| RNF10 | Documentação | Swagger UI em `/swagger-ui.html` e este README. |
| RNF11 | Qualidade | Testes unitários (JUnit 5/Mockito) das regras críticas e `@DataJpaTest` nas consultas. |
| RNF12 | Integridade | Exclusão lógica (`ativo`) para clientes, usuários e veículos com histórico. |

## 5. Modelo de dados e diagrama de classes

O diagrama abaixo é renderizado automaticamente pelo GitHub (Mermaid).

```mermaid
classDiagram
    direction LR

    class Usuario {
        +Long id
        +String nome
        +String email
        +String senhaHash
        +Perfil perfil
        +boolean ativo
        +autenticar() Token
    }
    class Cliente {
        +Long id
        +String nome
        +String cpf
        +String telefone
        +String endereco
        +boolean ativo
        +possuiCnhValida() boolean
    }
    class Habilitacao {
        +Long id
        +String numeroCnh
        +String categoria
        +LocalDate validade
        +estaVencida() boolean
    }
    class Filial {
        +Long id
        +String nome
        +String cidade
        +String endereco
        +String telefone
    }
    class Categoria {
        +Long id
        +String nome
        +BigDecimal valorDiaria
        +BigDecimal valorMultaDia
        +BigDecimal caucao
        +calcularDiarias(int dias) BigDecimal
    }
    class Veiculo {
        +Long id
        +String placa
        +String marca
        +String modelo
        +int ano
        +int quilometragem
        +StatusVeiculo status
        +boolean ativo
        +estaDisponivel(inicio, fim) boolean
    }
    class Locacao {
        +Long id
        +LocalDateTime retiradaPrevista
        +LocalDateTime devolucaoPrevista
        +LocalDateTime retiradaReal
        +LocalDateTime devolucaoReal
        +int kmInicial
        +int kmFinal
        +StatusLocacao status
        +BigDecimal valorTotal
        +calcularValorPrevisto() BigDecimal
        +registrarRetirada(int km) void
        +registrarDevolucao(int km) void
        +cancelar(String motivo) void
    }
    class Opcional {
        +Long id
        +String nome
        +BigDecimal valorDia
    }
    class LocacaoOpcional {
        +Long id
        +int quantidade
        +BigDecimal valorDia
    }
    class Pagamento {
        +Long id
        +BigDecimal valor
        +LocalDateTime dataPagamento
        +FormaPagamento forma
        +TipoPagamento tipo
    }
    class Manutencao {
        +Long id
        +String tipo
        +LocalDate dataInicio
        +LocalDate dataFim
        +BigDecimal custo
    }

    Usuario "0..1" -- "0..1" Cliente : acesso
    Cliente "1" -- "1" Habilitacao : possui
    Cliente "1" -- "*" Locacao : realiza
    Veiculo "1" -- "*" Locacao : é alugado em
    Categoria "1" -- "*" Veiculo : classifica
    Filial "1" -- "*" Veiculo : filial atual
    Filial "1" -- "*" Locacao : retirada
    Filial "1" -- "*" Locacao : devolução
    Locacao "1" -- "*" LocacaoOpcional : contém
    Opcional "1" -- "*" LocacaoOpcional : é contratado em
    Locacao "1" -- "*" Pagamento : recebe
    Veiculo "1" -- "*" Manutencao : passa por
```

**Relacionamentos e mapeamento JPA**

| Relacionamento | Tipo | Anotações JPA |
| --- | --- | --- |
| Cliente — Habilitacao | 1:1 | `@OneToOne(cascade = ALL, orphanRemoval = true)` em `Cliente` |
| Usuario — Cliente | 1:1 (opcional) | `@OneToOne` em `Cliente` (lado dono, `usuario_id`) |
| Cliente — Locacao | 1:N | `@ManyToOne` em `Locacao` / `@OneToMany(mappedBy = "cliente")` em `Cliente` |
| Veiculo — Locacao | 1:N | `@ManyToOne` em `Locacao` |
| Categoria — Veiculo | 1:N | `@ManyToOne` em `Veiculo` |
| Filial — Veiculo | 1:N | `@ManyToOne` em `Veiculo` |
| Filial — Locacao (retirada e devolução) | 1:N (duas associações) | dois `@ManyToOne` em `Locacao`: `filialRetirada` e `filialDevolucao` |
| Locacao — Opcional | N:M | tabela associativa `LocacaoOpcional` (com `quantidade` e `valorDia`), via dois `@ManyToOne` |
| Locacao — Pagamento | 1:N | `@ManyToOne` em `Pagamento` |
| Veiculo — Manutencao | 1:N | `@ManyToOne` em `Manutencao` |

> A relação N:M entre `Locacao` e `Opcional` é modelada como entidade associativa porque guarda atributos próprios (quantidade e valor cobrado por dia).

## 6. Dicionário de dados

| Entidade (tabela) | Campo | Tipo | Restrições |
| --- | --- | --- | --- |
| Usuario (`usuarios`) | id | Long | PK, auto incremento |
| | nome | String(120) | nome de exibição |
| | email | String(120) | único, não nulo |
| | senhaHash | String(100) | não nulo (BCrypt) |
| | perfil | Enum `Perfil` | `ADMIN`, `ATENDENTE`, `CLIENTE` |
| | ativo | boolean | padrão `true` |
| Cliente (`clientes`) | id | Long | PK |
| | nome | String(120) | não nulo |
| | cpf | String(11) | único, não nulo |
| | telefone | String(20) | |
| | endereco | String(200) | |
| | ativo | boolean | padrão `true` |
| | habilitacao_id | Long | FK → `habilitacoes`, único |
| | usuario_id | Long | FK → `usuarios`, único, opcional |
| Habilitacao (`habilitacoes`) | id | Long | PK |
| | numeroCnh | String(20) | único, não nulo |
| | categoria | String(3) | não nulo (A, B, AB…) |
| | validade | LocalDate | não nulo |
| Categoria (`categorias`) | id | Long | PK |
| | nome | String(60) | único, não nulo |
| | valorDiaria | BigDecimal(10,2) | > 0 |
| | valorMultaDia | BigDecimal(10,2) | ≥ 0 |
| | caucao | BigDecimal(10,2) | ≥ 0 |
| Filial (`filiais`) | id | Long | PK |
| | nome | String(80) | não nulo |
| | cidade | String(80) | não nulo |
| | endereco | String(200) | |
| | telefone | String(20) | |
| Veiculo (`veiculos`) | id | Long | PK |
| | placa | String(8) | única, não nula |
| | marca / modelo | String(60) | não nulos |
| | ano | int | não nulo |
| | quilometragem | int | ≥ 0 |
| | status | Enum `StatusVeiculo` | `DISPONIVEL`, `ALUGADO`, `EM_MANUTENCAO` |
| | ativo | boolean | padrão `true` |
| | categoria_id / filial_id | Long | FK → `categorias` / `filiais` |
| Opcional (`opcionais`) | id | Long | PK |
| | nome | String(60) | único, não nulo |
| | valorDia | BigDecimal(10,2) | ≥ 0 |
| Locacao (`locacoes`) | id | Long | PK |
| | retiradaPrevista / devolucaoPrevista | LocalDateTime | não nulos; devolução > retirada |
| | retiradaReal / devolucaoReal | LocalDateTime | preenchidos na retirada/devolução |
| | kmInicial / kmFinal | int | km final ≥ km inicial |
| | status | Enum `StatusLocacao` | `RESERVADA`, `ATIVA`, `FINALIZADA`, `CANCELADA` |
| | valorTotal | BigDecimal(10,2) | calculado |
| | motivoCancelamento | String(200) | opcional |
| | cliente_id / veiculo_id | Long | FK, não nulas |
| | filial_retirada_id / filial_devolucao_id | Long | FK → `filiais` |
| LocacaoOpcional (`locacao_opcionais`) | id | Long | PK |
| | quantidade | int | ≥ 1 |
| | valorDia | BigDecimal(10,2) | valor cobrado no ato |
| | locacao_id / opcional_id | Long | FK; par único |
| Pagamento (`pagamentos`) | id | Long | PK |
| | valor | BigDecimal(10,2) | > 0 |
| | dataPagamento | LocalDateTime | não nulo |
| | forma | Enum `FormaPagamento` | `PIX`, `CARTAO`, `DINHEIRO` |
| | tipo | Enum `TipoPagamento` | `SINAL`, `SALDO`, `MULTA` |
| | locacao_id | Long | FK, não nula |
| Manutencao (`manutencoes`) | id | Long | PK |
| | tipo | String(60) | não nulo |
| | dataInicio / dataFim | LocalDate | fim ≥ início |
| | custo | BigDecimal(10,2) | ≥ 0 |
| | veiculo_id | Long | FK, não nula |

## 7. Matriz de rastreabilidade

| RF | Endpoints REST | Entidades envolvidas |
| --- | --- | --- |
| RF01 | `POST /auth/login`, `POST /auth/registro` | Usuario, Cliente, Habilitacao |
| RF02 | `GET/POST /usuarios`, `GET/PUT/DELETE /usuarios/{id}`, `PATCH /usuarios/{id}/status` | Usuario |
| RF03 | `POST /clientes`, `GET /clientes`, `GET /clientes/{id}`, `PUT /clientes/{id}`, `DELETE /clientes/{id}`, `PUT /clientes/{id}/habilitacao` | Cliente, Habilitacao, Usuario |
| RF04 | `GET/POST /categorias`, `GET/PUT/DELETE /categorias/{id}` | Categoria |
| RF05 | `GET/POST /filiais`, `GET/PUT/DELETE /filiais/{id}` | Filial |
| RF06 | `GET/POST /veiculos`, `GET/PUT/DELETE /veiculos/{id}`, `PUT/GET/DELETE /veiculos/{id}/imagem` (foto) | Veiculo, Categoria, Filial |
| RF07 | `GET /veiculos/disponiveis?inicio=&fim=&filialId=&categoriaId=` | Veiculo, Categoria, Filial, Locacao, Manutencao |
| RF08 | `GET/POST /opcionais`, `GET/PUT/DELETE /opcionais/{id}` | Opcional |
| RF09 | `POST /locacoes` | Locacao, LocacaoOpcional, Opcional, Cliente, Habilitacao, Veiculo, Categoria, Filial |
| RF10 | `PATCH /locacoes/{id}/retirada` | Locacao, Veiculo |
| RF11 | `PATCH /locacoes/{id}/devolucao` | Locacao, Veiculo, Filial, Categoria |
| RF12 | `PATCH /locacoes/{id}/cancelamento` | Locacao, Veiculo |
| RF13 | `POST /locacoes/{id}/pagamentos`, `GET /locacoes/{id}/pagamentos` | Pagamento, Locacao |
| RF14 | `GET/POST /manutencoes`, `PUT/DELETE /manutencoes/{id}` | Manutencao, Veiculo |
| RF15 | `GET /locacoes?clienteId=&veiculoId=&filialId=&status=`, `GET /locacoes/{id}`, `GET /locacoes/cliente/{id}`, `GET /locacoes/veiculo/{id}/historico` | Locacao, Cliente, Veiculo, Manutencao |

## 8. Regras de negócio

- **RN01** — Um veículo não pode ter duas locações (`RESERVADA` ou `ATIVA`) nem manutenção em períodos que se sobrepõem.
- **RN02** — Não é possível reservar com CNH vencida na data de devolução prevista.
- **RN03** — Valor previsto = diárias da categoria × dias + soma dos opcionais (valor/dia × quantidade × dias).
- **RN04** — Na devolução, atraso gera multa = dias de atraso × `valorMultaDia` da categoria.
- **RN05** — Transições de status válidas: `RESERVADA → ATIVA → FINALIZADA`; `RESERVADA → CANCELADA`.
- **RN06** — Soma dos pagamentos não pode ultrapassar o valor da locação; o saldo devedor é informado na consulta.
- **RN07** — Clientes só enxergam as próprias locações.

## 9. Estrutura do projeto

```
projeto_web/
├── pom.xml
├── README.md
├── frontend/                # front-end separado (HTML/CSS/JS nativo) que consome a API via fetch/JSON
│   ├── login.html           # Login e autocadastro de clientes
│   ├── index.html           # Painel: indicadores + consulta de disponibilidade
│   ├── locacoes.html        # Reservas, retiradas, devoluções e pagamentos
│   ├── usuarios.html        # Gerenciamento de usuários (ADMIN)
│   ├── veiculos.html        # Frota em cards com foto + CRUD de veículos
│   ├── clientes.html        # CRUD de clientes e habilitação
│   ├── cadastros.html       # CRUD de categorias, filiais e opcionais
│   ├── css/estilo.css
│   └── js/                  # api.js (cliente HTTP) + um script por tela
└── src/
    ├── main/
    │   ├── java/br/edu/catolicasc/locafacil/
    │   │   ├── LocaFacilApplication.java
    │   │   ├── config/          # OpenAPI (Swagger), CORS e dados iniciais
    │   │   ├── controller/
    │   │   ├── dto/
    │   │   ├── entity/          # @Entity (11 classes) e enums
    │   │   ├── exception/       # @RestControllerAdvice
    │   │   ├── repository/      # JpaRepository
    │   │   └── service/
    │   └── resources/
    │       ├── application.properties           # H2 em memória (padrão)
    │       └── application-postgres.properties  # perfil PostgreSQL
    └── test/java/                               # PersistenciaTest, testes de service e controller
```

## 10. Como executar

Pré-requisitos: **JDK 17 ou superior** (testado com 21 e 25; no JDK 25 os testes usam `-Dnet.bytebuddy.experimental=true`, já configurado no `pom.xml`). O Maven **não** precisa estar instalado: o projeto traz o Maven Wrapper (`mvnw` / `mvnw.cmd`), que baixa o Maven sozinho na primeira execução. Se preferir um Maven instalado, troque `./mvnw` por `mvn` nos comandos. O **PostgreSQL 14+** só é necessário no perfil `postgres`; sem ele a aplicação sobe com H2 em memória e já vem com dados de exemplo (3 categorias, 2 filiais, 3 opcionais, 3 veículos e 2 clientes).

### 10.1 Back-end (API REST)

```bash
# 1. clonar
git clone https://github.com/brunow27/projeto_web.git
cd projeto_web

# 2. executar com H2 em memória (console em /h2-console)
./mvnw spring-boot:run        # Windows (PowerShell/CMD): .\mvnw.cmd spring-boot:run

# 3. testes
./mvnw test                   # Windows: .\mvnw.cmd test
```

Com a aplicação no ar:

| O quê | Endereço |
| --- | --- |
| API REST | `http://localhost:8080` |
| **Swagger UI** | `http://localhost:8080/swagger-ui.html` |
| Especificação OpenAPI (JSON) | `http://localhost:8080/v3/api-docs` |
| Console do H2 | `http://localhost:8080/h2-console` (JDBC URL `jdbc:h2:mem:locafacil`, usuário `sa`) |

As fotos dos veículos são enviadas como `multipart/form-data` (campo `arquivo`; JPG, PNG, WEBP ou GIF, até 5 MB) e gravadas em disco na pasta `uploads/` (configurável pela propriedade `locafacil.uploads`). Essa pasta fica fora do Git.

Para usar o PostgreSQL, defina as variáveis de ambiente e ative o perfil `postgres`:

```bash
export DB_URL=jdbc:postgresql://localhost:5432/locafacil
export DB_USER=postgres
export DB_PASSWORD=postgres
./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres
```

No PowerShell, use `$env:DB_URL="..."` para as variáveis e aspas no parâmetro: `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=postgres"`.

Para subir sem os dados de exemplo: `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--locafacil.dados-iniciais=false"`.

### 10.2 Front-end

O front-end é estático e fica em `frontend/`, separado da API. Ele consome a API em `http://localhost:8080` por HTTP/JSON. O CORS está configurado no back-end.

**Com a API já em execução, abra outro PowerShell:**

```powershell
cd caminho\para\projeto_web\frontend
npx http-server -p 5500 -c-1
```

O comando utiliza Node.js/npm, não exige Python e desativa o cache dos arquivos estáticos durante o desenvolvimento. Depois, acesse **`http://localhost:5500/login.html`**. O endereço `http://localhost:5500` também leva ao login quando não há sessão autenticada.

Para parar o servidor estático, pressione `Ctrl + C` no terminal. Para encerrar a API, faça o mesmo no terminal do Spring Boot.

Se preferir, também é possível usar a extensão Live Server do VS Code. Para apontar o front-end para uma API em outro endereço, execute no console do navegador `localStorage.setItem("locafacil.api", "http://host:porta")` e recarregue.

| Tela | Arquivo | Funcionalidades principais |
| --- | --- | --- |
| Login e cadastro | `login.html` | Login JWT e autocadastro de clientes com dados de CNH |
| Painel | `index.html` | Indicadores e consulta de veículos disponíveis por período |
| Veículos | `veiculos.html` | Frota em cards, fotos, filtros e CRUD de veículos |
| Clientes | `clientes.html` | CRUD de clientes e habilitações |
| Categorias, filiais e opcionais | `cadastros.html` | CRUD dos cadastros de apoio |
| Locações | `locacoes.html` | Reservas, cancelamento, retirada, devolução e pagamentos |
| Usuários | `usuarios.html` | CRUD, perfis e ativação/desativação (ADMIN) |

As operações são realizadas pela API REST. Erros de validação (HTTP 400), conflitos (HTTP 409), falhas de autenticação (HTTP 401) e falta de permissão (HTTP 403) são apresentados na interface.


### 10.3 Primeiro acesso, autenticação e perfis

A API agora exige JWT nas rotas privadas. Na primeira inicialização local, o projeto cria um administrador:

| Campo | Valor padrão local |
|---|---|
| E-mail | `admin@locafacil.local` |
| Senha | `Admin@123456` |

As credenciais também ficam visíveis no painel **Login para teste** da tela inicial, para facilitar a avaliação. Essa conta é criada automaticamente pelo `AdminInicial` na inicialização local, caso ainda não exista.

Acesse `http://localhost:5500/login.html`. A própria tela apresenta as credenciais locais de demonstração (`admin@locafacil.local` / `Admin@123456`). Entre como administrador para cadastrar usuários ADMIN/ATENDENTE, informando nome e e-mail, ou crie uma conta de cliente pela opção de cadastro. O cabeçalho exibe o nome do usuário e oferece o botão **Sair**. O cadastro público cria automaticamente Usuario + Cliente + Habilitacao, sempre com perfil CLIENTE.

Para alterar o administrador inicial, configure antes de iniciar a API:

- `ADMIN_EMAIL`
- `ADMIN_INITIAL_PASSWORD` (mínimo de 8 caracteres)
- `ADMIN_BOOTSTRAP_ENABLED=false` para desabilitar a criação automática após o primeiro cadastro
- `JWT_SECRET` com pelo menos 32 bytes aleatórios

Perfis: **ADMIN** gerencia usuários e todos os cadastros; **ATENDENTE** gerencia cadastros operacionais, retiradas, devoluções e recebimentos; **CLIENTE** consulta veículos, cria reservas, acompanha suas próprias locações e consulta pagamentos. Clientes não conseguem consultar dados de outros clientes.

### 10.4 Principais endpoints adicionados

| Operação | Método e rota | Acesso |
|---|---|---|
| Login | `POST /auth/login` | Público |
| Cadastro de cliente | `POST /auth/registro` | Público |
| CRUD de usuários | `GET/POST /usuarios`, `GET/PUT/DELETE /usuarios/{id}` | ADMIN |
| Ativar/desativar usuário | `PATCH /usuarios/{id}/status` | ADMIN |
| Criar reserva | `POST /locacoes` | Autenticado |
| Listar locações | `GET /locacoes` | Autenticado; cliente vê apenas as próprias |
| Consultar locação | `GET /locacoes/{id}` | Dono ou equipe |
| Registrar retirada/devolução | `PATCH /locacoes/{id}/retirada`, `PATCH /locacoes/{id}/devolucao` | ADMIN/ATENDENTE |
| Cancelar reserva | `PATCH /locacoes/{id}/cancelamento` | Dono ou equipe |
| Pagamentos | `GET/POST /locacoes/{id}/pagamentos` | Consulta: dono/equipe; registro: equipe |
| Histórico por cliente/veículo | `GET /locacoes/cliente/{id}`, `GET /locacoes/veiculo/{id}/historico` | Dono/equipe ou equipe, respectivamente |

No Swagger, execute `POST /auth/login`, copie `accessToken` e clique em **Authorize** para informar `Bearer <token>`. A documentação OpenAPI continua pública.

### 10.5 Testes automatizados e validação

Execute a suíte completa na raiz do projeto:

```powershell
.\mvnw.cmd test
```

A suíte cobre persistência e relacionamentos JPA, serviços, controllers, JWT e o fluxo integrado de autenticação, permissões, cadastro de cliente, reserva e cancelamento. A última validação no GitHub Actions executou **62 testes, com 0 falhas e 0 erros**.

### 10.6 Observações para demonstração e produção

- Para avaliação local, utilize as credenciais padrão exibidas na tela de login.
- O banco H2 padrão é em memória: os dados são recriados quando a aplicação reinicia. Isso é adequado para demonstração; use o perfil `postgres` quando precisar persistir dados.
- Em ambientes compartilhados ou produção, substitua a senha inicial e configure `ADMIN_EMAIL`, `ADMIN_INITIAL_PASSWORD`, `ADMIN_BOOTSTRAP_ENABLED=false` após criar o administrador e uma chave forte em `JWT_SECRET`.
- O JWT padrão do `application.properties` é somente para desenvolvimento local.
- A pasta `uploads/` armazena fotos localmente. Em hospedagem, configure volume persistente ou armazenamento externo.
- Durante o desenvolvimento local, use `npx http-server -p 5500 -c-1` para evitar que o navegador reutilize versões antigas dos arquivos JavaScript.

## 11. Cronograma e escopo das etapas

| Data | Marco |
| --- | --- |
| 26/10 | **Etapa 1** (4 pts): documento de concepção e requisitos, diagrama de classes UML, 5+ entidades JPA, repositórios Spring Data |
| 16/11 | N2 |
| 23/11 | **Etapa 2** (6 pts) |
| 30/11 | Entrega final |
| 07/12 | N-1 |
| 14/12 | Resultado final |

**Checklist da Etapa 1**

- [x] Documento de concepção e requisitos (seções 1 a 3 do template)
- [x] Diagrama de classes UML com tipos, métodos, relacionamentos e cardinalidades
- [x] Mínimo de 5 entidades `@Entity` com relacionamentos mapeados (11 entidades)
- [x] Repositórios `JpaRepository` (11 repositórios + `PersistenciaTest`)
- [x] Matriz de rastreabilidade RF × endpoints × entidades
- [x] Link do repositório e identificação da equipe enviados pelo líder (entrega realizada)

**Checklist da Etapa 2**

- [x] Tratamento de erros padronizado (`@RestControllerAdvice`)
- [x] CRUD de categorias, filiais e opcionais (RF04, RF05, RF08)
- [x] Veículos, manutenções e consulta de disponibilidade (RF06, RF07, RF14)
- [x] Clientes e habilitação (RF03)
- [x] Usuários (RF02): CRUD, desativação e perfis ADMIN/ATENDENTE/CLIENTE
- [x] Locações e pagamentos (RF09–RF13, RF15): reserva, disponibilidade, retirada, devolução, cancelamento, histórico e saldo devedor
- [x] Segurança: JWT stateless, BCrypt e autorização por perfil (RF01, RNF05, RNF06)
- [x] Documentação OpenAPI/Swagger (RNF10)

**Checklist da entrega final (Opção A)**

- [x] Back-end isolado em Spring Boot (API REST, JSON)
- [x] Swagger/OpenAPI ativo em `/swagger-ui.html`, com todos os endpoints, verbos (GET, POST, PUT, DELETE) e modelos
- [x] Front-end separado (`frontend/`) com telas de painel, login/cadastro, veículos, clientes, cadastros, locações e usuários, consumindo a API via HTTP/JSON
- [x] CRUD completo e funcional: veículos, clientes, categorias, filiais, opcionais, manutenções e usuários
- [x] Fluxo de locação: reserva, retirada, devolução, cancelamento e pagamentos
- [x] Upload de foto dos veículos e tela de frota em cards

**Observações para execução e produção**

- O administrador inicial local é criado com `admin@locafacil.local` / `Admin@123456`. Altere imediatamente essas credenciais em ambientes compartilhados.
- `JWT_SECRET` deve ser configurada com uma chave aleatória longa em produção; a chave padrão do `application.properties` é somente para desenvolvimento local.
- O banco padrão H2 é em memória e reinicia com dados de demonstração; use o perfil `postgres` para persistência permanente.
- A pasta `uploads/` guarda as fotos em disco local e precisa de volume persistente ou armazenamento externo em hospedagem.
- A API valida o token e consulta o usuário a cada requisição para reconhecer contas desativadas e alterações de perfil.
