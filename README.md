# Atividade 9 - Sistema de Clínica com agenda de horários, agendamentos e Spring Security

Projeto desenvolvido para a disciplina de Programação Web II do curso de
Sistemas para Internet do IFTO - _Campus_ Palmas.

Aplicação web para gerenciamento de pacientes, médicos, secretários,
horários, agendamentos e consultas, com autenticação e controle de acesso por perfil. Utiliza herança
entre entidades JPA, fragmentos HTML do Thymeleaf e Bootstrap 5.

## Tecnologias

- Java 17
- Spring Boot 4.1.1 (Web MVC, Data JPA, Validation, Security, DevTools)
- Hibernate (implementação JPA)
- Thymeleaf e Thymeleaf Extras Spring Security
- Bootstrap 5.3.8 (via CDN)
- Banco de dados H2
- Maven

## Autenticação e controle de acesso

Os usuários e perfis ficam no banco de dados. No login, o
`UsuarioDetailsService` busca a conta e o Spring Security compara a senha
digitada com o hash BCrypt armazenado.

| Perfil | Acesso |
|---|---|
| Visitante | Login, cadastro de paciente, recuperação de usuário, Privacidade, Termos e Contato |
| `PACIENTE` | Horários livres, agendar para si, remarcar, cancelar (com desfazer), marcar retorno gratuito, as próprias consultas |
| `MEDICO` | Agenda do dia dos seus pacientes, chamar para consulta, observação e conclusão do atendimento, gerar e remover os seus horários, histórico de consultas |
| `SECRETARIO` | Agenda do dia de todos os médicos, registrar chegada, chamar, concluir, antecipar e marcar falta, agendar para qualquer paciente (com cadastro rápido), confirmar em lote, gerar e remover horários, cadastro de pacientes e redefinição da senha deles |
| `ADMIN` | Tudo do secretário, mais exclusão de consultas e de pacientes, gerenciamento de médicos e secretários e redefinição de senha de qualquer pessoa |

O paciente pode se cadastrar sozinho e já entra no sistema. Médicos e
secretários são cadastrados somente pelo administrador. O perfil inicial é
definido pelo sistema, e não pelo formulário.

### Contas iniciais

| Usuário | Senha | Perfil |
|---|---|---|
| `admin` | `admin` | ADMIN |
| `secretario` | `123` | SECRETARIO |
| `roberto`, `juliana`, `marcos`, `patricia`, `helena`, `rodrigo` | `123` | MEDICO |
| `ana`, `carlos`, `mariana`, `joao`, `fernanda`, `lucas`, `beatriz`, `rafael`, `camila`, `thiago`, `larissa`, `gustavo` | `123` | PACIENTE |

As senhas acima servem apenas para estudo.

## Fragmentos HTML e layout

As páginas da aplicação não repetem mais cabeçalho, navbar e rodapé - cada
uma reutiliza um conjunto de fragmentos comuns, definidos em
`templates/fragments/`:

| Fragmento | Responsabilidade |
|---|---|
| `layout.html` | Molde geral de toda página: recebe o `<head>` e o `<main>` como parâmetros e monta a estrutura completa em volta deles |
| `head.html` | Metadados, título da página (recebido como parâmetro) e o CDN do Bootstrap |
| `header.html` | Navbar, com o item do menu correspondente à seção atual destacado automaticamente |
| `footer.html` | Rodapé e os scripts do Bootstrap e das máscaras de formulário |
| `campos.html` | Campos comuns dos formulários de pacientes, médicos e secretários: nome, CPF, contato, data de nascimento, conta e mensagens de erro |

Cada view (`list.html`, `form.html`, `detalhes.html`) declara apenas seu
próprio `<head>` (com o título da página) e seu `<main>` - o restante da
estrutura vem do `layout.html`.

### Navbar com item ativo dinâmico

O item destacado na navbar não é fixo: a classe `NavegacaoControllerAdvice`
identifica, a partir da URL da requisição, em qual seção da aplicação o
usuário está (horários, agendamentos, consultas, pacientes, médicos ou secretários) e disponibiliza essa
informação para a view através do atributo `paginaAtual`. Como o Thymeleaf
compartilha o mesmo contexto entre a página principal e os fragmentos que
ela utiliza, esse valor fica acessível dentro de `header.html` sem precisar
ser repassado manualmente por cada página.

### Bootstrap e responsividade

A interface é construída com Bootstrap 5, complementado por uma folha de
estilos própria (`static/css/styles.css`) enxuta, restrita à identidade
visual do projeto: a paleta de cores, aplicada sobrescrevendo as variáveis
CSS dos componentes do Bootstrap (`--bs-btn-*`, `--bs-navbar-*`,
`--bs-table-hover-bg`), e os indicadores de foco para navegação por teclado.
Espaçamento, grade e responsividade ficam inteiramente a cargo do Bootstrap.
Todas as views usam `class="container-md"`, e a folha de estilos própria limita
sua largura máxima em 1140px - o Bootstrap, por padrão, permitiria que ela
crescesse até 1320px em telas muito largas. Os campos dos formulários são
organizados em `row`/`col-md-*`, dispostos lado a lado em telas médias/grandes
e empilhados em telas estreitas. A navbar colapsa em um menu do tipo "hambúrguer" abaixo de 992px de largura.

## Modelo de dados

### Hierarquia de herança

A modelagem original de `Paciente` e `Medico` foi reorganizada em uma
hierarquia de herança, com os atributos comuns concentrados na superclasse:

```
Pessoa (abstrata)
├── id, telefone, email, usuario
│
├── PessoaFisica (abstrata)
│   ├── nome, cpf, dataNascimento
│   │
│   ├── Paciente
│   ├── Medico
│   └── Secretario
│
└── PessoaJuridica
    └── razaoSocial, cnpj
```

| Entidade | Atributos próprios | Atributos herdados |
|---|---|---|
| `Pessoa` | id, telefone, email, usuario | - |
| `PessoaFisica` | nome, cpf, dataNascimento | telefone, email |
| `Paciente` | consultas | id, telefone, email, nome, cpf, dataNascimento |
| `Medico` | crm, consultas | id, telefone, email, nome, cpf, dataNascimento |
| `Secretario` | - | id, telefone, email, nome, cpf, dataNascimento |

`PessoaJuridica` faz parte da hierarquia conforme pedido na atividade, mas
não possui CRUD próprio no sistema.

Todas as subclasses de `Pessoa` herdam também a conta (`usuario`).

| Entidade | Atributos |
|---|---|
| `Usuario` | id, usuario, senha, ativo, trocarSenha, tokenRedefinicao, tokenValidoAte, perfis |
| `Perfil` | id, nome |

### Estratégia de mapeamento

A herança é mapeada com `@Inheritance(strategy = InheritanceType.TABLE_PER_CLASS)`,
declarada na superclasse `Pessoa`. Cada classe concreta (`Paciente`, `Medico`,
`Secretario`, `PessoaJuridica`) gera sua própria tabela, com todas as colunas herdadas
repetidas nela. Não existem tabelas para as classes abstratas `Pessoa` e
`PessoaFisica`.

Como consequência dessa estratégia, o identificador é gerado por uma única
sequência (`pessoa_seq`), compartilhada entre todas as subclasses. Isso
garante que um paciente e um médico nunca tenham o mesmo id, mesmo estando
em tabelas diferentes.

### Relacionamentos

| Entidade | Atributos próprios | Relacionamentos |
|---|---|---|
| Paciente | (herda de PessoaFisica) | 1 paciente para 0..* agendamentos |
| Medico | crm, valorConsulta, duracaoConsulta (herda de PessoaFisica) | 1 médico para 0..* horários |
| Agenda | data, horario, valor, duracao, situacao | 0..* horários para 1 médico; 1 horário para 0..* agendamentos |
| Agendamento | situacao (AGENDADO, REALIZADO, CANCELADO, FALTOU), confirmado, motivoCancelamento, retornoDe | 0..* agendamentos para 1 horário e 1 paciente |
| Consulta | valor, observacao, atendida, emConsulta | 1 consulta para 1 agendamento |
| Pessoa | usuario | 1 pessoa para 0..1 usuário (com cascade) |
| Usuario | perfis | 1..* usuários para 1..* perfis (tabela `usuario_perfil`) |

A consulta não guarda paciente, médico nem data: ela fica ligada ao
agendamento (`id_agendamento`, único), e esses dados são buscados por ele
(agendamento → paciente; agendamento → horário → médico, data e horário).
Um horário pode ter vários agendamentos porque o cancelado fica no histórico
e o horário volta a ficar livre.

## Funcionalidades

- Cadastrar, listar, atualizar e excluir pacientes
- Cadastrar, listar, atualizar e excluir médicos
- Cadastrar e excluir horários na agenda dos médicos, com valor e duração
  copiados do médico; sem horário no passado nem repetido
- Agendar um horário livre, confirmar a presença e cancelar com motivo
  (o paciente até 24h antes)
- Registrar a chegada do paciente no dia, o que cria a consulta
- Marcar a falta do paciente (situação FALTOU) depois que o horário começou;
  o horário não volta a ficar livre, e a quantidade de faltas aparece para a
  equipe nas listas de pacientes e de agendamentos
- Agenda do dia na página inicial: o médico vê os seus agendamentos de hoje, e
  o secretário e o administrador veem todos, com Registrar chegada e Faltou; o
  nome do paciente abre a página dele, e o do médico (para o secretário e o
  administrador) abre as consultas do médico
- Janela de confirmação com título e botão próprios para cada ação (Excluir ou
  Marcar falta)
- Feriados de data fixa (nacionais, do Tocantins e de Palmas) destacados no
  calendário de horários
- Editar a observação da consulta; excluir a consulta (somente o administrador)
  devolve o agendamento para AGENDADO
- Cadastrar, listar, atualizar e excluir secretários
- Criar a conta de acesso junto com o cadastro da pessoa
- Autocadastro de pacientes, com entrada automática no sistema
- Login, logout e opção "lembrar de mim"
- Trocar a senha na edição do cadastro
- Exibir o nome de usuário, somente leitura, na edição do cadastro
- Registrar a data de nascimento de pacientes, médicos e secretários
- Exigir 18 anos ou mais de médicos e secretários
- Impedir o mesmo CPF em mais de um cadastro, mesmo de tipos diferentes
- "Minhas consultas" do médico ou paciente logado
- Bloqueio de CPF e nome de usuário repetidos
- Visualizar todas as consultas de um paciente; o médico não vê o valor das
  consultas do paciente com outros médicos, e o total soma só as suas
- Visualizar todas as consultas realizadas por um médico
- Validação dos formulários com mensagens exibidas ao usuário, incluindo
  validação de formato para telefone, e-mail e CPF
- Bloqueio da exclusão de pacientes e médicos que possuam consultas,
  agendamentos ou horários, e de horários com histórico
- Máscaras de digitação para telefone e CPF nos formulários
- Interface responsiva, reutilizando cabeçalho, navbar e rodapé por meio de
  fragmentos HTML do Thymeleaf
- Listagens e campos de seleção ordenados alfabeticamente por nome
- Mensagens de erro e sucesso dispensáveis pelo usuário (alertas do Bootstrap)

### Atividade 9: usabilidade (menos cliques nas tarefas do dia a dia)

- **Agenda do dia** na página inicial de médico, secretário e administrador, com
  cartões de resumo (Próximas, Atrasados, Não confirmados, Chegaram, Em consulta,
  Atendidas, Faltaram, Cancelados), filtros, busca, ordenação, paginação (10, 25,
  50, 100) e rolagem automática até o próximo paciente. Agendado com mais de
  30 minutos de atraso passa para Atrasados
- **Fluxo da consulta:** Registrar chegada → Chamar para consulta (um paciente por
  médico; com aviso e escolha se já houver outro) → Concluir atendimento, que
  também pode ser feito direto de "Chegou", pedindo confirmação se outro paciente
  do médico estiver em consulta. A observação pode ser escrita antes de chamar
- **Antecipar:** passa um agendado de hoje para o primeiro horário livre mais cedo
  do mesmo médico
- **Confirmar presença em lote** e atalho "Amanhã: N sem confirmação"
- **Remarcar** e **cancelar com desfazer**; mensagem "Marcar outro horário"
- **Retorno gratuito** em até 30 dias, com o mesmo médico (etiqueta Retorno)
- **Agendar para o paciente** com busca por nome ou CPF e **cadastro rápido** em
  janela, deixando o novo paciente já selecionado
- **Gerar horários:** valor e duração já preenchidos com os do médico e editáveis,
  dois turnos, atalhos "Seg a Sex" e de período, prévia, botão "Limpar datas e
  horários" e **remoção de horários livres** de um período
- Calendário com alternância "Somente livres" / "Todos os horários"
- Telefone como link `tel:` e ícone do WhatsApp
- **Login com informações da clínica** (equipe, endereço) e páginas de Privacidade,
  Termos de uso e Contato; o autocadastro exige o aceite dos termos
- **Recuperação de acesso:** nome, CPF e nascimento mostram o usuário; com e-mail
  cadastrado, o sistema informa que um link de redefinição foi enviado (o envio é
  **simulado**: o link aparece no console do servidor e vale 1 hora). Sem acesso ao
  e-mail, o secretário (pacientes) ou o administrador (qualquer pessoa) gera uma
  senha temporária, e a pessoa é obrigada a trocá-la no primeiro acesso
- Visual global suavizado em `styles.css` (cartões, tabelas, botões, campos)

## Estrutura do projeto

```
src/main/java/br/edu/ifto/clinica/
├── controller/          # Recebe as requisições e define as views
│                          Inclui o NavegacaoControllerAdvice, que expõe
│                          a seção atual para destacar o item da navbar
├── model/
│   ├── entity/          # Entidades JPA (Pessoa, PessoaFisica, PessoaJuridica,
│   │                       Paciente, Medico, Secretario, Agenda,
│   │                       Agendamento, Consulta,
│   │                       Usuario, Perfil)
│   ├── security/        # Regras de acesso e busca dos usuários para o login
│   ├── validation/      # Grupos de validação (Cadastro e Edicao)
│   └── repository/      # Acesso ao banco de dados com Spring Data JPA
└── ConfiguracaoSpringMvc.java

src/main/resources/
├── templates/
│   ├── fragments/        # layout, head, header e footer, reutilizados por todas as views
│   ├── pacientes/
│   ├── medicos/
│   ├── secretarios/
│   ├── agenda/
│   ├── agendamentos/
│   ├── consultas/
│   ├── legal/            # Privacidade, Termos de uso e Contato
│   ├── error/            # Páginas 403 e 404
│   ├── home.html
│   ├── login.html
│   ├── recuperar.html, redefinir-senha.html, trocar-senha.html
├── static/
│   ├── css/              # Folha de estilos própria
│   └── js/               # Máscaras dos formulários, interface.js (confirmações,
│                           filtros automáticos, rolagem, atalhos), calendário
│                           (agenda-calendario.js) e prévia dos horários
│                           (previa-horarios.js), separados do HTML
├── import.sql            # Dados iniciais
└── application.properties
```

## Como executar

Pré-requisitos: JDK 17 ou superior.

```bash
./mvnw spring-boot:run
```

No Windows:

```bash
mvnw.cmd spring-boot:run
```

A aplicação fica disponível em `http://localhost:8080`. Sem login, ela abre a
página de login; depois de entrar, a página inicial.

## Banco de dados

O H2 é utilizado em modo arquivo (`./clinicadb.mv.db`), com a propriedade
`ddl-auto=create-drop`: o esquema é recriado a cada inicialização e os dados do
`import.sql` são carregados novamente.

Para manter os dados entre execuções, altere em `application.properties`:

```properties
spring.jpa.hibernate.ddl-auto=update
```

O console do H2 fica em `http://localhost:8080/h2-console`, com os seguintes dados:

| Campo | Valor |
|---|---|
| JDBC URL | `jdbc:h2:file:./clinicadb` |
| User Name | `sa` |
| Password | `sa` |

## Dados iniciais

O arquivo `import.sql` é lido pelo Hibernate após a criação do esquema. Como as
instruções ocupam mais de uma linha, foi necessário configurar o extrator
apropriado em `application.properties`:

```properties
spring.jpa.properties.hibernate.hbm2ddl.import_files_sql_extractor=multi-line
```

Ao final do arquivo, o contador da sequência compartilhada de Pessoa e os das
colunas de autoincremento de Consulta, Perfil e Usuario são reiniciados, pois os registros
iniciais são inseridos com identificadores explícitos.

## Testes automáticos

Ficam fora desta pasta, em `Atividade9/`, e precisam do sistema recém-iniciado (banco recriado):

```bash
python3 testes-automaticos.py http://localhost:8080   # requisições HTTP, todos os perfis
python3 testes-de-tela.py http://localhost:8080       # navegador real (Playwright): clica e confere a tela
```

O segundo exige `pip install playwright` e `playwright install chromium`. Os roteiros manuais estão em `Testes-manuais.md`.
