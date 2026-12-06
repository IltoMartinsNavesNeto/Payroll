<p align="center">
  <img src="docs/logo/payroll-hcm-horizontal-cor.svg" alt="Payroll HCM" height="72">
</p>

<p align="center">
  Sistema de gestão de pessoas (HCM) com regras da CLT, multiempresa e automações configuráveis sem programar.
</p>

---

## 📌 Visão geral

O **Payroll HCM** cuida do ciclo de vida do colaborador: da estrutura da empresa à admissão, movimentações, férias, afastamentos e desligamento. As regras trabalhistas são validadas no servidor, e cada empresa pode personalizar o comportamento do sistema com **gatilhos**, **botões** e **ações agendadas**.

O cálculo da folha (INSS, IRRF, FGTS, holerite) e o eSocial ainda não existem; os dados cadastrais já estão prontos para essa etapa.

## 🚀 Funcionalidades

| Área | O que existe hoje |
|---|---|
| **Estrutura organizacional** | Empresas (matriz criada automaticamente), filiais com a mesma raiz de CNPJ, departamentos com hierarquia e centro de custo, cargos com CBO e faixa salarial, feriados (nacionais fixos já cadastrados) |
| **Parâmetros de RH por empresa** | Salário mínimo, jornadas máximas, contrato de experiência, % de reajuste sem aprovação, Empresa Cidadã, regras de férias, alertas, prazo de rescisão, bloqueio de readmissão, padrão da matrícula |
| **Colaboradores** | Admissão com validações, ficha completa, **foto** (recorte no navegador, envio na admissão ou na ficha), dependentes, campos personalizados, histórico de movimentações |
| **Movimentações** | Alteração salarial com aprovação por outro usuário e vigência futura, transferência, promoção e troca de gestor |
| **Férias** | Períodos aquisitivos automáticos, direito conforme faltas, fracionamento, abono, bloqueio de início perto de feriado/DSR, pagamento em dobro |
| **Afastamentos** | Licenças com duração legal e encaminhamento ao INSS acima de 15 dias |
| **Desligamento** | Aviso prévio proporcional, prazo de pagamento, estabilidades que bloqueiam a dispensa, cancelamento |
| **Aprovações** | Caixa de aprovações salariais (quem solicita não aprova) |
| **Automações** | Gatilhos ANTES/DEPOIS de gravar, botões personalizados na ficha (barra compacta + menu "Mais ações"), ações agendadas por cron, testador de expressões e log de execuções |
| **Caixa de entrada** | Notificações e tarefas geradas pelas automações |
| **Painel** | Indicadores (ativos, admissões, férias, pendências) |
| **Guia de configuração** | Checklist dentro do sistema que se marca sozinho conforme a empresa é configurada |
| **Segurança** | Login JWT, papéis ADMIN / RH / GESTOR / COLABORADOR, isolamento por empresa |
| **Interface** | Identidade visual própria (logo "monograma P humano"), tema **claro e escuro** (ou igual ao sistema), layout responsivo |

As regras de negócio em detalhe estão no [guia de configuração](docs/GUIA-CONFIGURACAO-HCM.md#6-regras-de-negócio-aplicadas-automaticamente).

## 🛠️ Stack

**Backend** (`Payroll/`)
- Java 21 · Spring Boot 4.1 · Maven
- Spring Security com JWT (HS256)
- Spring Data JPA / Hibernate 7 (`ddl-auto=validate`)
- PostgreSQL + Flyway (migrações `V1` a `V6`)
- SpEL em modo restrito para as condições das automações
- springdoc-openapi (Swagger UI)
- Envio de e-mail por SMTP com fila

**Frontend** (`frontend/`)
- React 19 · TypeScript · Vite 8
- MUI 9 (Material UI) com tema claro/escuro próprio
- React Router 7 · fonte Inter

**Testes**
- JUnit 5 + Spring Boot Test, com PostgreSQL embutido (zonky): os testes nunca tocam no seu banco.

## 📂 Estrutura

```text
📦 Payroll (repositório)
├── 📂 Payroll/                       backend Spring Boot
│   └── src/main/java/br/com/payroll/
│       ├── common/                   entidade base, erros da API, validação de documentos (CPF, CNPJ, PIS)
│       ├── config/                   segurança/CORS, auditoria, OpenAPI
│       ├── seguranca/                login, JWT, usuários e papéis
│       ├── organizacao/              empresas, filiais, departamentos, cargos, feriados, parâmetros
│       ├── colaborador/              admissão, ficha, foto, férias, afastamentos, desligamento, dependentes
│       ├── automacao/                gatilhos, botões, agendamentos, ações, notificações, tarefas
│       └── painel/                   indicadores e guia de configuração
│   └── src/main/resources/db/migration/   V1..V6 (Flyway)
├── 📂 frontend/                      React + Vite
│   └── src/ (components/, pages/, tema.ts, modo.tsx, api.ts)
├── 📂 docs/
│   ├── GUIA-CONFIGURACAO-HCM.md      instalação e configuração passo a passo
│   └── logo/                         logo em SVG e guia da marca
└── 📂 dbDiagram/                     diagrama e planilha do modelo de dados
```

## ▶️ Como rodar

Pré-requisitos: **Java 21**, **Maven 3.9+**, **Node.js 20+**. O PostgreSQL só é necessário no modo normal.

### Modo desenvolvimento (sem instalar banco)

Backend, com PostgreSQL embutido na porta 54329 (dados em `Payroll/target/pgdata-dev`, apagados com `mvn clean`):

```powershell
cd Payroll; mvn spring-boot:test-run "-Dspring-boot.test-run.main-class=br.com.payroll.PayrollDev"
```

Frontend:

```powershell
cd frontend; npm install; npm run dev
```

Acesse http://localhost:5173 com `admin@payroll.local` / `Admin@12345`.

### Modo normal (com o seu PostgreSQL)

Defina as variáveis de ambiente (ou um `Payroll/src/main/resources/application-local.properties`, que fica fora do git) e rode `mvn spring-boot:run`:

| Variável | Para que serve |
|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | conexão com o PostgreSQL (padrão `localhost:5432/payroll`, `postgres`/`postgres`) |
| `PAYROLL_JWT_SECRET` | segredo dos tokens, mínimo 32 caracteres. **Troque em produção** |
| `PAYROLL_ADMIN_EMAIL`, `PAYROLL_ADMIN_SENHA` | administrador criado na primeira subida (sem senha, uma aleatória aparece uma vez no log) |
| `PAYROLL_CORS` | origens permitidas do frontend (padrão `http://localhost:5173`) |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USER`, `MAIL_PASSWORD` | SMTP dos e-mails das automações |

| Endereço | O quê |
|---|---|
| http://localhost:5173 | frontend (o Vite redireciona `/api` para o backend) |
| http://localhost:8080 | API REST |
| http://localhost:8080/swagger-ui.html | documentação interativa da API |

Build de produção do frontend: `npm run build` (saída em `frontend/dist`).

O passo a passo completo da configuração de uma empresa, das automações e das expressões está em **[docs/GUIA-CONFIGURACAO-HCM.md](docs/GUIA-CONFIGURACAO-HCM.md)**.

## 🧪 Testes

```powershell
cd Payroll; mvn test
```

Cobrem o fluxo completo do HCM (empresa → admissão → movimentações → férias → desligamento), as regras trabalhistas e o envio/validação da foto.

## 📈 Status

| Área | Status |
|---|---|
| Estrutura organizacional e parâmetros | ✅ Pronto |
| Cadastro e ciclo de vida do colaborador | ✅ Pronto |
| Regras CLT (admissão, salário, férias, afastamentos, desligamento) | ✅ Pronto |
| Automações (gatilhos, botões, agendamentos) | ✅ Pronto |
| Frontend (tema claro/escuro, logo, responsivo) | ✅ Pronto |
| Testes automatizados | ✅ Fluxo principal e regras |
| Documentação | ✅ README + guia de configuração |
| Cálculo da folha (INSS, IRRF, FGTS, holerite) | ⏳ Não iniciado |
| eSocial | ⏳ Não iniciado |
| Agendador com várias instâncias (lock distribuído) | ⏳ Não iniciado: rode uma única instância com o agendador ligado |

## 🔐 Observações de segurança

- Nunca commite credenciais. `application-local.properties` está no `.gitignore`.
- Troque `PAYROLL_JWT_SECRET` e a senha do administrador inicial antes de usar fora do ambiente local.
