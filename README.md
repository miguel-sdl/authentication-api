# Authentication API

## Descrição

Esse projeto é uma API desenvolvida em `Java 25` que implementa autenticação e autorização utilizando **Spring Security** e **JWT**. O projeto utiliza **Docker** e **MySQL** para persistência de dados e **Maven** para gerenciamento de dependências.

O sistema permite operações de **CRUD** para `Car`, exigindo autenticação com perfil **USER** ou **ADMIN**, dependendo da operação.

Além da autenticação baseada em JWT, foi implementado um fluxo de autenticação com **Refresh Token**, incluindo rotação de tokens, detecção de reutilização e logout. O objetivo do projeto é colocar em prática conhecimentos sobre o ecossistema Spring, segurança de APIs e gerenciamento de sessões de autenticação.

## Autenticação e Gerenciamento de Sessões

A autenticação utiliza dois tipos de tokens:

- **Access Token:** JWT utilizado para autenticar as requisições aos endpoints protegidos. É retornado no body da resposta do endpoint de login.
- **Refresh Token:** Token utilizado para renovar o Access Token quando necessário. É gerado a partir de um UUID e armazenado no cliente exclusivamente por meio de um cookie `HttpOnly`.

O gerenciamento dos Refresh Tokens é realizado por meio de sessões armazenadas no banco de dados.

### Funcionalidades implementadas

- **Rotação de Refresh Tokens:** A cada utilização de um Refresh Token válido, o token anterior é revogado e um novo par de tokens (Access Token e Refresh Token) é emitido.
- **Detecção de reutilização:** Caso um Refresh Token já utilizado seja apresentado novamente, o sistema identifica a reutilização e inativa todas as sessões do usuário, protegendo contra possíveis ataques de replay.
- **Validação de expiração:** Refresh Tokens expirados não podem ser utilizados para renovar a autenticação.
- **Logout:** Permite encerrar a sessão atual, revogando o Refresh Token correspondente e removendo o cookie do cliente.
- **Armazenamento seguro:** Apenas o hash HMAC-SHA256 do Refresh Token é armazenado no banco de dados. O token original não é persistido.
- **Proteção do cookie:** O Refresh Token é enviado exclusivamente por meio de um cookie `HttpOnly`, impedindo seu acesso direto por JavaScript no navegador.
- **Configuração por variáveis de ambiente:** As secrets e os tempos de expiração dos tokens podem ser configurados por variáveis de ambiente, com valores padrão caso não sejam informados.

## Endpoints

A API possui os seguintes endpoints:

### Autenticação

- `POST /auth/register`: Cadastra um novo usuário.
- `POST /auth/login`: Verifica as credenciais do usuário e, caso sejam válidas, retorna um Access Token no body da resposta e um Refresh Token em um cookie `HttpOnly`.
- `POST /auth/refresh`: Valida o Refresh Token recebido pelo cookie, revoga o token utilizado e emite um novo par de tokens.
- `POST /auth/logout`: Revoga o Refresh Token da sessão atual e remove o cookie do cliente.

### Carros

- `POST /car`: Cadastra um novo carro.
- `GET /car`: Retorna todos os carros cadastrados.
- `GET /car/{id}`: Retorna o carro com o ID especificado.
- `GET /car/find?`: Retorna os carros com o nome passado como parâmetro.
- `PUT /car`: Atualiza os dados de um carro.
- `DELETE /car/{id}`: Remove um carro.

Os endpoints `/auth/register` e `/auth/login` não exigem autenticação.

O endpoint `/auth/refresh` utiliza o Refresh Token enviado no cookie para realizar a renovação da autenticação, enquanto o endpoint `/auth/logout` permite revogar a sessão atual.

Para os demais endpoints de carros, é necessário estar autenticado. As operações de **PUT** e **DELETE** exigem autenticação com perfil **ADMIN**.

Após iniciar a aplicação, é possível acessar a documentação interativa dos endpoints pelo Swagger:

http://localhost:8080/swagger-ui/index.html#/

## Tecnologias Utilizadas

- *Java 25*
- *Spring Web*, *Spring Data*, *Spring Security* e *Spring Validation*
- *JWT*
- *Maven*
- *Docker*
- *MySQL*

## Como Executar a Aplicação

**1. Clone o repositório**

```bash
git clone https://github.com/miguel-sdl/authentication-api.git
cd authentication-api
```

**2. Inicialize o container Docker**

```bash
docker-compose up -d
```

**3. Execute a aplicação**

```bash
mvn spring-boot:run
```

Após a inicialização, a API estará disponível em:

http://localhost:8080


## Testes

O projeto possui testes **unitários** e **de integração**, cobrindo os principais fluxos da aplicação:

- Testes das operações CRUD de carros.
- Testes de tratamento de exceções.
- Testes de criação e validação de JWT.
- Testes de autenticação e autorização nos endpoints da API.
- Testes do fluxo de login e geração dos tokens.
- Testes de criação e retorno do cookie contendo o Refresh Token.
- Testes de renovação e rotação de Refresh Tokens.
- Testes de validação de expiração dos Refresh Tokens.
- Testes de detecção de reutilização de tokens e inativação das sessões do usuário.
- Testes de logout e revogação de sessões.

Para executar os testes unitários:

```bash
mvn test
```

Para executar os testes de integração:

```bash
mvn verify -P integration-tests
```
## Autor
 - Miguel Sousa Dela Libera


