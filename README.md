# ⚡ Tech Challenge - Lambda de Autenticação

Repositório da **Function Serverless** responsável pela autenticação via CPF/CNPJ na plataforma Tech Challenge Fase 3 da FIAP.

## 🏗️ Arquitetura

```
                    ┌──────────────────────────────────────┐
                    │            AWS us-east-1              │
                    │                                      │
  Cliente           │  ┌─────────────┐   ┌─────────────┐  │
  CPF/CNPJ  ───────▶│  │ API Gateway │──▶│   Lambda    │  │
                    │  │ (HTTP API)  │   │ AuthHandler │  │
                    │  └─────────────┘   └──────┬──────┘  │
                    │                           │          │
                    │                    ┌──────▼──────┐  │
                    │                    │ RDS          │  │
                    │                    │ PostgreSQL   │  │
                    │                    │ (Verifica    │  │
                    │                    │  cliente)    │  │
                    │                    └─────────────┘  │
                    │                                      │
                    │  ←── JWT Token ──────────────────    │
                    └──────────────────────────────────────┘
```

### Fluxo de Autenticação
1. Cliente envia `cpf` (e opcionalmente `cnpj`) via POST
2. Lambda valida o formato do CPF/CNPJ
3. Lambda consulta o RDS para verificar se o cliente existe e está ativo
4. Se válido: gera e retorna **JWT Token** (24h de validade)
5. Se inválido: retorna 401 Unauthorized

## 🛠️ Tecnologias

| Tecnologia | Versão | Propósito |
|---|---|---|
| Java | 21 | Runtime da Lambda |
| AWS Lambda | - | Função serverless |
| AWS SAM | - | Framework de deploy |
| AWS API Gateway | HTTP API | Exposição do endpoint |
| PostgreSQL JDBC | 42.x | Conexão com RDS |
| JJWT | 0.11.x | Geração de tokens JWT |
| GitHub Actions | - | CI/CD automático |

## 📋 Pré-requisitos

- AWS CLI configurado
- AWS SAM CLI instalado
- Java 21 JDK
- Maven 3.9+
- Permissões AWS: AWSLambdaFullAccess, AmazonAPIGatewayAdministrator

## 🔐 Secrets necessários (GitHub Actions)

| Secret | Descrição |
|---|---|
| `AWS_ACCESS_KEY_ID` | Chave de acesso AWS |
| `AWS_SECRET_ACCESS_KEY` | Chave secreta AWS |
| `AWS_REGION` | Região AWS (us-east-1) |
| `DB_HOST` | Endpoint do RDS |
| `DB_USERNAME` | Usuário do banco |
| `DB_PASSWORD` | Senha do banco |
| `JWT_SECRET` | Chave para assinar JWTs |

## 🚀 Deploy

### Automático (CI/CD)
Push para a branch `main` dispara:
1. Build Maven do JAR
2. `sam package` (empacota e faz upload para S3)
3. `sam deploy` (cria/atualiza Lambda + API Gateway)
4. Output dos ARNs e URLs

### Manual
```bash
# Build
mvn clean package -DskipTests

# Package (faz upload para S3)
sam package \
  --template-file template.yaml \
  --output-template-file packaged.yaml \
  --resolve-s3

# Deploy
sam deploy \
  --template-file packaged.yaml \
  --stack-name tech-challenge-lambda \
  --capabilities CAPABILITY_IAM \
  --parameter-overrides \
    DBHost=SEU_RDS_HOST \
    DBUsername=postgres \
    DBPassword=SUA_SENHA \
    JWTSecret=SEU_JWT_SECRET
```

## 📡 Endpoints

### POST /auth
Autentica um cliente pelo CPF e retorna um JWT.

**Request:**
```json
{
  "cpf": "123.456.789-00"
}
```

**Response 200:**
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "type": "Bearer",
  "expiresIn": 86400
}
```

**Response 401:**
```json
{
  "error": "Cliente não encontrado ou inativo"
}
```

### GET /health
Health check da função.

## 🔄 CI/CD Pipeline

```
Push → main
    ├── Checkout code
    ├── Setup Java 21
    ├── mvn clean package
    ├── sam package (upload JAR → S3)
    └── sam deploy (Lambda + API Gateway)
        ├── Output: Lambda ARN
        └── Output: API Gateway URL
```

## 📁 Estrutura

```
tech-challenge-lambda/
├── .github/
│   └── workflows/
│       └── deploy.yml           # Pipeline CI/CD
├── src/
│   └── main/
│       └── java/
│           └── com/lambda/
│               └── AuthHandler.java  # Handler principal
├── template.yaml                # SAM template
├── pom.xml                      # Dependências Maven
└── README.md
```

## 🤝 Colaborador avaliador

- **soat-architecture** — adicionado como colaborador para avaliação

## 📌 Decisões de Arquitetura

- **Java 21** escolhido pela compatibilidade com o ecossistema Spring e suporte a records
- **AWS SAM** usado para simplificar o deploy de Lambda + API Gateway com um único template
- **JWT com JJWT** para tokens stateless compatíveis com o Spring Security da aplicação principal
- **Conexão direta ao RDS** (sem pool de conexões) adequado para função serverless com cold start controlado
