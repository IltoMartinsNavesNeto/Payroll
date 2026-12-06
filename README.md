# 📌 Projeto

> Sistema em desenvolvimento.

---

# 🚀 Funcionalidades

> 🚧 Em desenvolvimento...

---

# 🛠️ Stack Tecnológica

## 💻 Backend

- ☕ Java 21 (LTS)
- 🌱 Spring Boot
- 🗄️ Spring Data JPA (Hibernate)
- 🔐 Spring Security
- 📦 Maven

---

## 🗃️ Banco de Dados

- 🐘 PostgreSQL
- 🔄 Flyway (controle de migrações)

---

## 🎨 Front-end

- ⚛️ React
- 📘 TypeScript
- ⚡ Vite
- 🎨 Material UI **ou** Tailwind CSS

---

## 🌐 API

- REST API
- Swagger / OpenAPI para documentação

---

## 🔑 Autenticação

- JWT (JSON Web Token)

---

## 🧪 Testes

- JUnit 5
- Mockito

---

## 📂 Versionamento

- Git
- GitHub

---

# 📋 Estrutura do Projeto

```text
📦 Projeto
├── 📂 backend
├── 📂 frontend
├── 📂 docs
└── 📄 README.md
```

---

# 🎯 Objetivos

- Desenvolver uma API REST escalável.
- Aplicar boas práticas de arquitetura.
- Utilizar autenticação segura com JWT.
- Versionar banco de dados com Flyway.
- Criar uma interface moderna utilizando React.
- Manter alta cobertura de testes.

---

# 📈 Status

| Área | Status |
|------|--------|
| Backend | 🚧 Em desenvolvimento |
| Front-end | 🚧 Em desenvolvimento |
| Banco de Dados | 🚧 Em desenvolvimento |
| API | 🚧 Em desenvolvimento |
| Testes | ⏳ Não iniciado |
| Documentação | ⏳ Não iniciado |

---

# 📝 Observações

- Projeto utilizando Java 21 (LTS).
- Arquitetura baseada em Spring Boot.
- Banco PostgreSQL com migrações via Flyway.
- Front-end desenvolvido em React + TypeScript.
---

# ⚙️ Como rodar e configurar o HCM

Passo a passo completo (variáveis de ambiente, banco, primeira empresa e automações): [docs/GUIA-CONFIGURACAO-HCM.md](docs/GUIA-CONFIGURACAO-HCM.md).

Atalho para desenvolvimento, sem instalar PostgreSQL:

```powershell
cd Payroll; mvn spring-boot:test-run "-Dspring-boot.test-run.main-class=br.com.payroll.PayrollDev"
cd frontend; npm install; npm run dev
```

Acesse http://localhost:5173 com `admin@payroll.local` / `Admin@12345`.
