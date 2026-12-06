# Guia de configuração do Payroll HCM

Este guia mostra como subir o sistema e configurar uma empresa do zero.

## 1. Pré-requisitos

| Ferramenta | Versão |
|---|---|
| Java (JDK) | 21 |
| Maven | 3.9+ |
| Node.js | 20+ |
| PostgreSQL | 14+ (ou use o banco embutido de desenvolvimento, item 2.1) |

## 2. Subir o backend (`Payroll/`)

### 2.1 Modo desenvolvimento: sem instalar banco

```powershell
cd Payroll
mvn spring-boot:test-run "-Dspring-boot.test-run.main-class=br.com.payroll.PayrollDev"
```

Esse modo sobe um PostgreSQL embutido na porta 54329. Os dados ficam em `Payroll/target/pgdata-dev` e são apagados com `mvn clean`.
Login: `admin@payroll.local` / `Admin@12345`.

### 2.2 Modo normal: com o seu PostgreSQL

Configure as variáveis de ambiente, ou um `Payroll/src/main/resources/application-local.properties`. Esse arquivo fica fora do git e não deve ser commitado.

| Variável | Para que serve | Padrão |
|---|---|---|
| `DB_URL` | JDBC do PostgreSQL | `jdbc:postgresql://localhost:5432/payroll` |
| `DB_USER` / `DB_PASSWORD` | credenciais do banco | `postgres` / `postgres` |
| `PAYROLL_JWT_SECRET` | segredo de assinatura dos tokens (**mín. 32 caracteres**) | valor de desenvolvimento: **troque em produção** |
| `PAYROLL_ADMIN_EMAIL` | e-mail do administrador criado na 1ª subida | `admin@payroll.local` |
| `PAYROLL_ADMIN_SENHA` | senha desse administrador | se vazio, uma senha aleatória é gerada e mostrada **uma vez** no log (WARN) |
| `PAYROLL_CORS` | origens do frontend | `http://localhost:5173` |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USER`, `MAIL_PASSWORD` | SMTP para os e-mails das automações | sem SMTP, os e-mails ficam na fila |

```powershell
cd Payroll
mvn spring-boot:run
```

O Flyway cria todas as tabelas (`db/migration/V1..V5`) na primeira subida.
- API: http://localhost:8080
- Documentação interativa (Swagger): http://localhost:8080/swagger-ui.html
- Testes: `mvn test`. Usam um banco embutido próprio e nunca tocam no seu banco.

## 3. Subir o frontend (`frontend/`)

```powershell
cd frontend
npm install
npm run dev
```

Acesse http://localhost:5173. O Vite redireciona `/api` para `localhost:8080`.
Para gerar a versão de produção, rode `npm run build`. O resultado fica em `frontend/dist`.

## 4. Configuração passo a passo (menu **Guia de configuração**)

A tela *Guia de configuração* acompanha o progresso. Cada passo é marcado sozinho quando o dado existe no sistema.

1. **Cadastrar a empresa** (*Empresas → Novo*). Informe razão social, CNPJ e regime tributário. A **matriz** e os **parâmetros de RH** são criados automaticamente. O CNPJ não pode ser alterado depois.
2. **Revisar os parâmetros de RH** (*Empresas → Parâmetros*). Este é o passo mais importante:
   - **Salário mínimo vigente.** O sistema vem com um valor padrão. **Confira o valor oficial do ano**, ou o piso da sua convenção coletiva.
   - Jornadas máximas: CLT 44h, estágio 30h, aprendiz.
   - Contrato de experiência: 45 + 45 dias, com soma máxima de 90.
   - **% de reajuste sem aprovação.** Acima dele, a alteração salarial fica pendente até outro usuário aprovar.
   - Empresa Cidadã: licença-maternidade de 180 dias e paternidade de 20 dias.
   - Antecedência mínima de férias, permissão para fracionar férias e redução salarial (só com acordo/CCT).
   - Dias de alerta (fim de experiência, férias vencendo), prazo de pagamento da rescisão (10 dias), bloqueio de readmissão (90 dias).
   - Prefixo e número inicial da matrícula.
3. **Filiais** (opcional). Cada estabelecimento tem CNPJ próprio com a **mesma raiz** (8 primeiros dígitos) da empresa.
4. **Departamentos**: hierarquia (departamento superior), centro de custo e responsável.
5. **Cargos**: CBO e **faixa salarial** (piso e teto). A faixa é validada na admissão, na promoção e no reajuste.
6. **Feriados.** Os nacionais fixos já vêm prontos. Cadastre os **móveis do ano** (Carnaval, Sexta-feira Santa, Corpus Christi) e os estaduais/municipais. Eles são usados na regra de início de férias.
7. **Usuários**:
   - **ADMIN** gerencia todas as empresas.
   - **RH** opera somente a própria empresa.
   - **GESTOR** consulta e usa os botões liberados. Vincule o gestor ao cadastro dele de colaborador.
   - **COLABORADOR** vê só as próprias notificações e tarefas.
   - Troque a senha do admin inicial em *menu do usuário → Trocar senha*.
8. **Campos personalizados** (opcional). São campos extras na ficha, por exemplo tamanho do uniforme. Ficam disponíveis nas automações como `extras.<chave>`.
9. **Automações**: ative os exemplos que já vêm prontos ou crie as suas (seção 5).
10. **SMTP** (opcional). Configure as variáveis `MAIL_*` para os e-mails saírem da fila.
11. **Admitir o primeiro colaborador** (*Colaboradores → Admitir*).

## 5. Personalização: gatilhos, botões e ações agendadas

Tudo é configurado em **Automações**, sem programar.

### Gatilhos (triggers)
Reagem a um **evento** de uma entidade:
- CRIAR, ATUALIZAR, INATIVAR, REATIVAR
- ADMITIR, ALTERAR_SALARIO, MOVIMENTAR, AFASTAR, PROGRAMAR_FERIAS, DESLIGAR

O **momento** define quando o gatilho roda:
- **ANTES de gravar**: pode **bloquear** a operação ou ajustar campos. Roda na mesma transação.
- **DEPOIS de gravar**: notifica, cria tarefas, envia e-mail ou chama webhooks. Só roda se a operação foi confirmada.

*Só se mudar os campos* limita o gatilho a alterações em campos específicos, por exemplo `salario,cargoId`.

### Botões personalizados
Aparecem no topo da ficha do colaborador. Você define:
- quais papéis podem usar o botão;
- uma condição de visibilidade, por exemplo `situacao == 'ATIVO'`;
- uma pergunta de confirmação.

### Ações agendadas
Rodam por horário (**cron com 6 campos**: `segundo minuto hora dia mês dia-da-semana`). Exemplos:
- `0 0 8 * * MON-FRI`: dias úteis às 8h
- `0 0 7 1 * *`: todo dia 1º às 7h
- `0 */30 * * * *`: a cada 30 minutos

Para cada registro da entidade que passar no **filtro**, as ações são executadas. As rotinas do sistema já vêm ativas, e você pode mudar o horário delas:

| Rotina | O que faz |
|---|---|
| `ATUALIZAR_SITUACOES` | atualiza a situação do colaborador (férias/afastado/ativo) e conclui férias |
| `APLICAR_REAJUSTES` | aplica as alterações salariais aprovadas quando chega a vigência |
| `GERAR_PERIODOS_AQUISITIVOS` | gera novos períodos aquisitivos e marca os vencidos |
| `ALERTA_FIM_EXPERIENCIA` | avisa o RH sobre experiências vencendo |
| `ALERTA_FERIAS_VENCENDO` | avisa o RH sobre férias perto do limite de concessão |
| `ENVIAR_EMAILS` | envia a fila de e-mails (a cada 5 min) |

O botão ▶ executa uma rotina na hora.

### Ações disponíveis
| Ação | Uso |
|---|---|
| Bloquear | somente em gatilho ANTES; impede a gravação com uma mensagem |
| Atualizar campo | altera um campo permitido. Um valor que começa com `=` é uma expressão |
| Notificar | envia para um usuário, um papel, o gestor do colaborador ou o próprio colaborador |
| Enviar e-mail | coloca o e-mail na fila |
| Webhook | envia os dados do registro em JSON para uma URL externa (integrações) |
| Criar tarefa | cria uma tarefa com prazo para um papel, um usuário ou o gestor |

### Expressões e modelos
- **Condições** usam SpEL em modo restrito (somente leitura). Exemplos:
  - `tipoContrato == 'CLT_INDETERMINADO' and salario > 5000`
  - `anterior.salario < salario`
  - `email == null`
  - `dataAdmissao.plusDays(90).isBefore(hoje)`
  - `extras.tamanhoUniforme == 'G'`
- **Textos** aceitam `{{campo}}`, por exemplo: `Bem-vindo(a), {{nome}} (matrícula {{matricula}})`.
- Variáveis extras:
  - `anterior.<campo>`: valor antes da alteração
  - `dados.<campo>`: dados do evento, por exemplo `dados.percentual` no reajuste
  - `evento`
  - `hoje`
- Use a aba **Testar expressões** antes de ativar uma automação. Ela mostra o resultado e todos os campos disponíveis.
- Todo disparo fica registrado no **Log de execuções**, com sucesso, erro ou bloqueio.

## 6. Regras de negócio aplicadas automaticamente

- **Admissão**:
  - CPF/PIS válidos e CPF sem duplicidade entre ativos
  - idade mínima de 16 anos; aprendiz de 14 a 24
  - jornada máxima por tipo de contrato
  - salário mínimo proporcional à jornada
  - faixa salarial do cargo
  - admissão retroativa limitada
  - readmissão bloqueada por 90 dias após dispensa sem justa causa
  - matrícula automática e primeiro período aquisitivo gerado
- **Salário**:
  - não permite redução, salvo parâmetro
  - aprovação acima do % configurado, e quem solicita não aprova
  - vigência futura aplicada pela rotina agendada
- **Movimentação**: transferência, promoção e troca de gestor, com histórico. Não permite ciclo de gestores.
- **Férias**:
  - direito conforme faltas (art. 130)
  - perda por afastamento acima de 180 dias (art. 133)
  - fracionamento em até 3 períodos, um com 14+ dias e os demais com 5+
  - abono de até 1/3
  - início não pode cair nos 2 dias antes de feriado ou DSR
  - antecedência mínima
  - pagamento em dobro após o período concessivo
- **Afastamentos**: licenças com a duração legal (Empresa Cidadã amplia); encaminhamento ao INSS acima de 15 dias.
- **Desligamento**:
  - aviso prévio proporcional (30 + 3 dias por ano, até 90)
  - prazo de pagamento
  - estabilidades bloqueiam a dispensa sem justa causa: afastamento ativo, acidentária de 12 meses, gestante
  - o desligamento pode ser cancelado
- **Dependentes**: IRRF (até 21 anos, ou 24 se universitário) e salário-família (até 14 anos).
- **Foto do colaborador**: enviada na admissão ou pela ficha (ícone de câmera). O navegador recorta em 512×512; o servidor aceita só JPG, PNG ou WebP (verificando o conteúdo real do arquivo), até 2 MB. Somente ADMIN e RH enviam ou removem; GESTOR visualiza.
- **Multiempresa**: usuários de RH e gestores só enxergam a própria empresa.

## 7. Fora do escopo atual

- Cálculo da folha (INSS, IRRF, FGTS, holerite) e eSocial. Os dados cadastrais já estão prontos para essa etapa.
- Bloqueio do agendador para múltiplas instâncias. Rode uma única instância com `payroll.agendador.habilitado=true`, ou desligue nas demais.
