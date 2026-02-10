
# Serviço Orquestrador de Processos

Este documento detalha o **Serviço Orquestrador de Processos**, uma aplicação Spring Boot desenvolvida para gerenciar o ciclo de vida de processos de negócio de forma robusta e escalável, utilizando **Event Sourcing** e **Arquitetura Hexagonal**.

---

## Índice

1. [Problema Resolvido](#1-problema-resolvido)
2. [Visão Geral do Sistema](#2-visão-geral-do-sistema)
3. [Fluxo de Eventos e Comunicação Assíncrona](#3-fluxo-de-eventos-e-comunicação-assíncrona)
4. [Arquitetura Hexagonal (Portas e Adaptadores)](#4-arquitetura-hexagonal-portas-e-adaptadores)
5. [Event Sourcing](#5-event-sourcing)
6. [Stack de Tecnologias](#6-stack-de-tecnologias)
7. [Decisões Já Tomadas](#7-decisões-já-tomadas)
8. [Pontos Abertos / Feedback Desejado](#8-pontos-abertos--feedback-desejado)

---

## 1. Problema Resolvido

Em muitos sistemas, a execução de processos de negócio complexos que envolvem múltiplos passos, estados e interações com diferentes sistemas pode se tornar um desafio. Problemas comuns incluem:

- **Complexidade de Estado:** Gerenciar as transições de estado de um processo, garantindo que apenas transições válidas ocorram.
- **Rastreabilidade:** Dificuldade em rastrear o progresso de um processo e identificar gargalos ou falhas.
- **Resiliência:** A necessidade de retomar processos a partir de um ponto de falha ou de garantir a idempotência das operações.
- **Acoplamento:** Forte acoplamento entre a lógica de negócio e os detalhes de infraestrutura (banco de dados, mensageria, APIs externas).

O Serviço Orquestrador de Processos resolve esses problemas centralizando a orquestração e o gerenciamento de processos, abstraindo a complexidade subjacente e fornecendo uma API consistente para interação.

---

## 2. Visão Geral do Sistema

O sistema é composto por dois serviços principais que se comunicam de forma assíncrona via AWS SNS/SQS:

- **Orquestrador de Processos (este serviço):** Responsável por receber requisições dos clientes, coordenar o ciclo de vida dos processos, publicar eventos de ação para o serviço executor e retornar o estado atualizado ao cliente após o processamento.
- **Serviço Executor (serviço externo):** Responsável por consumir os eventos de ação enviados pelo orquestrador, executar as operações necessárias (geração de PDFs, cancelamento, alteração de status, etc.) e publicar o resultado de volta ao orquestrador.

---

## 3. Fluxo de Eventos e Comunicação Assíncrona

### Diagrama de Fluxo

```mermaid
flowchart TD
    Client(["👤 Cliente"])
    Orchestrator["🔧 Orquestrador\n(este serviço)"]
    SNS1["📢 SNS\nprocess-action-requested-topic"]
    SQS1["📬 SQS\nprocess-action-requested-queue"]
    DLQ1["☠️ DLQ\nprocess-action-requested-dlq"]
    Executor["⚙️ Serviço Executor\n(PDF / Status)"]
    SNS2["📢 SNS\nprocess-state-changed-topic"]
    SQS2["📬 SQS\nprocess-state-changed-queue"]
    DLQ2["☠️ DLQ\nprocess-state-changed-dlq"]

    Client -->|"POST /processes"| Orchestrator
    Orchestrator -->|"1 - Persiste evento"| Orchestrator
    Orchestrator -->|"2 - Publica ProcessActionRequestedEvent"| SNS1
    SNS1 -->|"fan-out"| SQS1
    SQS1 -->|"3 - Consome evento"| Executor
    SQS1 -.->|"falha após retentativas"| DLQ1

    Executor -->|"4 - Processa ação\ngera PDF / cancela / altera status"| Executor
    Executor -->|"5 - Publica ProcessStateChangedEvent"| SNS2
    SNS2 -->|"fan-out"| SQS2
    SQS2 -->|"6 - Consome evento"| Orchestrator
    SQS2 -.->|"falha após retentativas"| DLQ2

    Orchestrator -->|"7 - Retorna processo atualizado"| Client

    style DLQ1 fill:#ffcccc,stroke:#cc0000,color:#000
    style DLQ2 fill:#ffcccc,stroke:#cc0000,color:#000
    style SNS1 fill:#fff3cd,stroke:#b8860b,color:#000
    style SNS2 fill:#fff3cd,stroke:#b8860b,color:#000
    style SQS1 fill:#d4edda,stroke:#155724,color:#000
    style SQS2 fill:#d4edda,stroke:#155724,color:#000
    style Orchestrator fill:#cce5ff,stroke:#004085,color:#000
    style Executor fill:#cce5ff,stroke:#004085,color:#000
```

### Tópicos e Filas

| Direção                 | Tipo                    | Nome                             | Descrição                                                 |
| ----------------------- | ----------------------- | -------------------------------- | --------------------------------------------------------- |
| Orquestrador → Executor | SNS (Tópico)            | `process-action-requested-topic` | Publica ações de processo a serem executadas              |
| Orquestrador → Executor | SQS (Fila principal)    | `process-action-requested-queue` | Fila consumida pelo Serviço Executor                      |
| Orquestrador → Executor | SQS (Dead Letter Queue) | `process-action-requested-dlq`   | Mensagens com falha persistente (Orquestrador → Executor) |
| Executor → Orquestrador | SNS (Tópico)            | `process-state-changed-topic`    | Publica o resultado das ações executadas                  |
| Executor → Orquestrador | SQS (Fila principal)    | `process-state-changed-queue`    | Fila consumida pelo Orquestrador                          |
| Executor → Orquestrador | SQS (Dead Letter Queue) | `process-state-changed-dlq`      | Mensagens com falha persistente (Executor → Orquestrador) |

### Dead Letter Queues (DLQs)

Ambas as filas principais possuem DLQs associadas para garantir resiliência. Mensagens que falharem após o número configurado de tentativas de processamento são movidas automaticamente para a DLQ correspondente, evitando bloqueio da fila principal e permitindo análise e reprocessamento manual posterior.

---

## 4. Arquitetura Hexagonal (Portas e Adaptadores)

A **Arquitetura Hexagonal** (Portas e Adaptadores) foi adotada por suas vantagens significativas:

- **Separação de Preocupações:** Isola a lógica de negócio principal (Core/Domínio) de detalhes de infraestrutura. O domínio não tem conhecimento de como é persistido, como eventos são publicados ou como é acessado via API REST.
- **Testabilidade:** O Core da aplicação pode ser testado independentemente de qualquer tecnologia externa, tornando os testes mais rápidos, fáceis de escrever e menos frágeis.
- **Manutenibilidade e Evolução:** Facilita a substituição de tecnologias de infraestrutura (e.g., trocar PostgreSQL por NoSQL, ou SNS/SQS por outro broker) sem impactar a lógica de negócio central.
- **Flexibilidade:** Permite que a aplicação seja impulsionada por diferentes tipos de atores (usuários via REST, outros sistemas via mensageria, jobs agendados) através de diferentes adaptadores de entrada.

### Estrutura de Pacotes

```
com.miqu3iasg.process_orchestrator_service
│
├── domain/                                    # NÚCLEO - Camada de Domínio (sem dependências externas)
│   ├── model/
│   │   ├── OnboardingProcess.java           # Entidade raiz do agregado
│   │   ├── ProcessState.java                # Enum com estados
│   │   ├── ProcessStep.java                 # Enum com steps e transições
│   │   ├── ProcessType.java                 # Enum com tipos de processo
│   │   └── ProcessSnapshot.java             # Value Object (snapshot)
│   │
│   ├── event/
│   │   ├── ProcessEvent.java                # Eventos internos (sealed interface)
│   │   └── ProcessEventUtils.java           # Utilitários para eventos
│   │
│   └── exception/
│       ├── IllegalTransitionException.java   # Exceção de transição inválida
│       └── ProcessDomainException.java       # Exceção base do domínio
│
├── application/                               # ORQUESTRAÇÃO - Camada de Aplicação
│   ├── port/
│   │   ├── in/                               # Portas de ENTRADA (use cases)
│   │   │   ├── StartOnboardingUseCase.java
│   │   │   ├── GetProcessUseCase.java
│   │   │   ├── AdvanceProcessStepUseCase.java
│   │   │   ├── CompleteProcessUseCase.java
│   │   │   ├── FailProcessUseCase.java
│   │   │   ├── CancelProcessUseCase.java
│   │   │   ├── PauseProcessUseCase.java
│   │   │   └── ResumeProcessUseCase.java
│   │   │
│   │   └── out/                              # Portas de SAÍDA (interfaces)
│   │       ├── persistence/
│   │       │   └── ProcessRepository.java
│   │       │
│   │       ├── messaging/
│   │       │   └── EventPublisher.java
│   │       │
│   │       ├── storage/
│   │       │   ├── DocumentStorage.java
│   │       │   └── DocumentMetadata.java
│   │       │
│   │       └── generation/
│   │           ├── TemplateRenderer.java
│   │           └── PdfGenerator.java
│   │
│   ├── service/                              # Implementação dos use cases
│   │   ├── StartOnboardingService.java
│   │   ├── GetProcessService.java
│   │   ├── AdvanceProcessStepService.java
│   │   ├── CompleteProcessService.java
│   │   ├── FailProcessService.java
│   │   ├── CancelProcessService.java
│   │   ├── PauseProcessService.java
│   │   └── ResumeProcessService.java
│   │
│   ├── command/                              # Commands (input models)
│   │   ├── StartOnboardingCommand.java
│   │   ├── AdvanceStepCommand.java
│   │   ├── CompleteProcessCommand.java
│   │   ├── FailProcessCommand.java
│   │   ├── CancelProcessCommand.java
│   │   ├── PauseProcessCommand.java
│   │   └── ResumeProcessCommand.java
│   │
│   ├── event/                                # Domain Events (para fora do contexto)
│   │   └── ProcessDomainEvent.java
│   │
│   └── exception/
│       ├── ProcessNotFoundException.java
│       ├── TemplateNotFoundException.java
│       ├── DocumentStorageException.java
│       └── ApplicationException.java
│
└── infrastructure/                            # ADAPTADORES - Camada de Infraestrutura
    │
    ├── adapter/
    │   ├── in/                               # Adaptadores de ENTRADA
    │   │   ├── rest/                         # API REST
    │   │   │   ├── ProcessController.java
    │   │   │   ├── AdminController.java
    │   │   │   ├── HealthController.java
    │   │   │   │
    │   │   │   ├── dto/
    │   │   │   │   ├── request/
    │   │   │   │   │   ├── StartOnboardingRequest.java
    │   │   │   │   │   └── FailProcessRequest.java
    │   │   │   │   │
    │   │   │   │   └── response/
    │   │   │   │       ├── ProcessResponse.java
    │   │   │   │       ├── ProcessDetailResponse.java
    │   │   │   │       └── ErrorResponse.java
    │   │   │   │
    │   │   │   ├── mapper/
    │   │   │   │   ├── ProcessDtoMapper.java
    │   │   │   │   └── CommandMapper.java
    │   │   │   │
    │   │   │   └── exception/
    │   │   │       ├── RestExceptionHandler.java
    │   │   │       └── ErrorCode.java
    │   │   │
    │   │   └── messaging/                    # Consumers (Workers) - SQS
    │   │       ├── consumer/
    │   │       │   ├── OnboardingStartedConsumer.java
    │   │       │   ├── ValidateDataConsumer.java
    │   │       │   ├── GenerateContractConsumer.java
    │   │       │   ├── StoreDocumentConsumer.java
    │   │       │   ├── SendNotificationConsumer.java
    │   │       │   └── PdfProcessResultConsumer.java           # NEW - Consome resultados do serviço de PDF
    │   │       │
    │   │       ├── handler/
    │   │       │   ├── ValidateDataHandler.java
    │   │       │   ├── GenerateContractHandler.java
    │   │       │   ├── StoreDocumentHandler.java
    │   │       │   ├── SendNotificationHandler.java
    │   │       │   └── PdfProcessResultHandler.java            # NEW - Processa resultados do PDF
    │   │       │
    │   │       ├── listener/                                   # NEW - SQS Listeners
    │   │       │   ├── SqsMessageListener.java                # NEW - Listener base/abstrato
    │   │       │   ├── ProcessOrchestrationQueueListener.java # NEW - Listener da fila de orquestração
    │   │       │   └── PdfResultQueueListener.java            # NEW - Listener da fila de resultados PDF
    │   │       │
    │   │       └── config/
    │   │           ├── SqsConsumerConfig.java                 # RENAMED from RabbitMqConsumerConfig
    │   │           ├── SqsListenerConfig.java                 # NEW - Configuração dos listeners
    │   │           └── MessageAttributesConfig.java           # NEW - Atributos e metadados de mensagens
    │   │
    │   └── out/                              # Adaptadores de SAÍDA
    │       ├── persistence/                  # JPA
    │       │   ├── ProcessRepositoryAdapter.java
    │       │   │
    │       │   ├── entity/
    │       │   │   ├── ProcessEntity.java
    │       │   │   └── ProcessEventEntity.java
    │       │   │
    │       │   ├── mapper/
    │       │   │   └── ProcessEntityMapper.java
    │       │   │
    │       │   └── jpa/
    │       │       └── ProcessJpaRepository.java
    │       │
    │       ├── messaging/                    # SNS/SQS Publisher
    │       │   ├── EventPublisherAdapter.java
    │       │   ├── SnsEventPublisher.java                     # RENAMED from RabbitMqEventPublisher
    │       │   │
    │       │   ├── publisher/                                 # NEW - Publishers específicos
    │       │   │   ├── ProcessEventSnsPublisher.java         # NEW - Publica eventos de processo
    │       │   │   └── PdfGenerationRequestPublisher.java    # NEW - Publica requisições de geração de PDF
    │       │   │
    │       │   ├── mapper/                                    # NEW - Mapeamento de mensagens
    │       │   │   └── SnsMessageMapper.java                 # NEW - Mapeia eventos para formato SNS
    │       │   │
    │       │   └── config/
    │       │       ├── SnsConfig.java                        # RENAMED from RabbitMqConfig
    │       │       ├── SqsConfig.java                        # NEW - Configuração SQS
    │       │       ├── AwsMessagingConfig.java               # NEW - Configuração geral AWS
    │       │       ├── TopicConfig.java                      # RENAMED from QueueConfig
    │       │       └── QueueConfig.java                      # NEW - Configuração de filas SQS
    │       │
    │       ├── storage/                      # MinIO/S3
    │       │   ├── DocumentStorageAdapter.java
    │       │   ├── MinioDocumentStorage.java
    │       │   │
    │       │   └── config/
    │       │       └── MinioConfig.java
    │       │
    │       └── generation/                   # Template & PDF
    │           ├── TemplateRendererAdapter.java
    │           ├── MarkdownTemplateRenderer.java
    │           ├── PdfGeneratorAdapter.java
    │           ├── OpenhtmltopdfGenerator.java
    │           │
    │           └── config/
    │               └── TemplateConfig.java
    │
    ├── configuration/                         # Configurações Spring
    │   ├── ApplicationConfig.java
    │   ├── SecurityConfig.java
    │   ├── WebConfig.java
    │   ├── AsyncConfig.java
    │   ├── ObservabilityConfig.java
    │   └── UseCaseConfig.java
    │
    └── common/                                # Utilitários compartilhados
        ├── correlation/
        │   ├── CorrelationIdFilter.java
        │   ├── CorrelationIdInterceptor.java
        │   └── CorrelationIdHolder.java
        │
        ├── logging/
        │   ├── LoggingAspect.java
        │   └── StructuredLogger.java
        │
        ├── monitoring/
        │   ├── MetricsCollector.java
        │   └── ProcessMetrics.java
        │
        └── util/
            ├── HashUtil.java
            └── JsonUtil.java

src/main/resources/
├── application.yml
├── application-dev.yml
├── application-prod.yml
│
├── db/
│   └── migration/
│       ├── V1__create_process_table.sql
│       ├── V2__create_process_event_table.sql
│       └── V3__create_document_metadata_table.sql
│
└── templates/
    └── contract-template.md

src/test/java/com/example/onboarding/
├── domain/
│   ├── OnboardingProcessTest.java
│   ├── ProcessStepTest.java
│   └── ProcessStateTest.java
│
├── application/
│   ├── service/
│   │   ├── StartOnboardingServiceTest.java
│   │   └── AdvanceProcessStepServiceTest.java
│   │
│   └── integration/
│       └── ProcessFlowIntegrationTest.java
│
└── infrastructure/
    ├── adapter/
    │   ├── rest/
    │   │   └── ProcessControllerTest.java
    │   │
    │   ├── messaging/
    │   │   ├── SnsEventPublisherTest.java              # NEW - Testes do publisher SNS
    │   │   └── SqsConsumerTest.java                    # NEW - Testes dos consumers SQS
    │   │
    │   └── persistence/
    │       └── ProcessRepositoryAdapterTest.java
    │
    └── testcontainers/
        ├── PostgresTestContainer.java
        ├── LocalStackTestContainer.java                # NEW - LocalStack para SNS/SQS local
        └── MinioTestContainer.java
```

---

## 5. Event Sourcing

O serviço adota **Event Sourcing** como estratégia de persistência do estado dos processos. Em vez de armazenar apenas o estado atual de um processo, **cada mudança de estado é registrada como um evento imutável** em um log de eventos (event store).

### Benefícios no Contexto do Orquestrador

- **Auditabilidade completa:** É possível reconstruir o histórico completo de qualquer processo, sabendo exatamente o que aconteceu, quando e em qual ordem.
- **Rastreabilidade e Debugging:** Facilita a investigação de falhas, permitindo "replay" de eventos para reproduzir o estado em qualquer ponto do tempo.
- **Consistência com mensageria:** Os eventos publicados no SNS são derivados diretamente dos eventos de domínio persistidos, garantindo consistência entre o estado interno e as notificações externas.
- **Resiliência a falhas:** Em caso de falha após a persistência do evento mas antes da publicação no SNS, o sistema pode reenfileirar eventos não publicados a partir do event store.
- **Evolução do modelo:** Novos comportamentos e projeções podem ser derivados do histórico de eventos sem necessidade de migrações complexas de dados.

### Fluxo de Event Sourcing

```
Comando recebido
      │
      ▼
Validação de transição de estado (domínio)
      │
      ▼
Geração do Evento de Domínio (imutável)
      │
      ▼
Persistência no Event Store (PostgreSQL)
      │
      ▼
Projeção do estado atual (read model)
      │
      ▼
Publicação no SNS (process-action-requested-topic)
```

---

## 6. Stack de Tecnologias

| Tecnologia | Versão / Detalhes | Finalidade |
|---|---|---|
| **Java** | 17+ | Linguagem principal |
| **Spring Boot** | 3.x | Framework base da aplicação |
| **Spring Web** | — | Exposição de endpoints REST |
| **Spring Data JPA** | — | Abstração de persistência |
| **Hibernate** | — | ORM para mapeamento objeto-relacional |
| **PostgreSQL** | — | Banco de dados relacional (event store + projeções) |
| **Flyway** | — | Versionamento e migração de schema |
| **AWS SNS** | — | Publicação de eventos (fan-out) |
| **AWS SQS** | — | Filas de mensagens e DLQs |
| **Spring Cloud AWS** | — | Integração com serviços AWS no Spring |
| **Maven** | — | Build e gerenciamento de dependências |
| **Lombok** | — | Redução de boilerplate (getters, builders, etc.) |

---

## 7. Decisões Já Tomadas

- **Spring Boot:** Framework escolhido pela vasta comunidade, ecossistema robusto e facilidade de desenvolvimento.
- **Maven:** Ferramenta de build e gerenciamento de dependências.
- **AWS SNS/SQS:** Escolhido para comunicação assíncrona e publicação/consumo de eventos, pela escalabilidade, durabilidade e integração nativa com o ecossistema AWS.
- **Dead Letter Queues (DLQs):** `process-action-requested-dlq` e `process-state-changed-dlq` garantem resiliência e evitam perda silenciosa de mensagens.
- **JPA/Hibernate com PostgreSQL:** Para persistência robusta do event store e das projeções de estado.
- **Flyway:** Gerenciamento de migrações de banco de dados, garantindo que o schema esteja sempre versionado.
- **Lombok:** Utilizado para reduzir boilerplate em classes Java.
- **Imutabilidade no Domínio:** Entidades de domínio (`Process`, `ProcessStep`) são projetadas para serem imutáveis, o que é essencial para a corretude do Event Sourcing.
- **Validação de Transições de Estado:** A lógica de transição de estado é encapsulada na entidade `Process`, garantindo que apenas mudanças válidas sejam permitidas, lançando `IllegalTransitionException` em caso contrário.

---

## 8. Pontos Abertos / Feedback Desejado

- **Estratégias de Compensação/Rollback (Sagas):** Como lidar com falhas em sistemas downstream após a publicação de um evento. Atualmente, o sistema assume que a publicação de eventos é o ponto de não-retorno para o processo. Seria interessante avaliar o padrão Saga (coreografado ou orquestrado) para compensações.
- **Definição de Workflow:** Atualmente, a sequência de passos do processo (`ProcessStep`) é definida estaticamente ou inferida. Seria interessante explorar uma forma mais dinâmica ou configurável de definir workflows, talvez através de um DSL (Domain Specific Language) ou um motor de regras.
- **Monitoramento e Observabilidade:** Quais ferramentas e métricas seriam mais úteis para monitorar saúde e desempenho em produção? Candidatos: AWS CloudWatch, OpenTelemetry, Micrometer + Grafana, Jaeger/Zipkin para tracing distribuído.
- **Segurança:** Estratégias de autenticação e autorização para as APIs de entrada, especialmente considerando diferentes tipos de clientes (sistemas internos vs. usuários externos). Candidatos: JWT, OAuth2, API Keys.
- **Testes de Integração:** Melhorar cobertura e robustez utilizando **Testcontainers** para simular PostgreSQL e LocalStack para simular SNS/SQS localmente.
- **Reprocessamento de DLQ:** Definir estratégia e tooling para monitorar DLQs e reprocessar mensagens com falha de forma segura e auditável.
- **Documentação Adicional:** Há alguma área específica do código ou da arquitetura que necessitaria de documentação mais aprofundada?
