# RAG-Muffin

> AI-powered document assistant for French SMEs — ask questions, get sourced answers from your own files.

[![CI](https://github.com/jrcourtault/rag-muffin/actions/workflows/ci.yml/badge.svg)](https://github.com/jrcourtault/rag-muffin/actions/workflows/ci.yml)
![Status](https://img.shields.io/badge/status-no%20longer%20developed-lightgrey)
![Java](https://img.shields.io/badge/Java-25-blue)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4-green)
![Angular](https://img.shields.io/badge/Angular-21-red)
![License](https://img.shields.io/badge/license-AGPL%20v3-blue)

---

## What is this?

RAG-Muffin is a **multi-tenant, multi-vertical Retrieval-Augmented Generation (RAG) platform** that lets businesses
query their own documents using natural language. Users upload files (PDFs, Word documents, spreadsheets…), the system indexes
them, and when a question is asked, it retrieves the most relevant passages and generates a sourced answer.

**Multi-tenant** — each client operates in an isolated **workspace** (strict data separation; one client never sees
another's documents), with its own RAG settings and LLM configuration. **Multi-vertical** — the same technical core
powers several business domains, each with its own prompts for answer generation and query rewriting.

The platform currently serves **6 verticals**:

| Vertical                        | Use case                                                            |
|---------------------------------|---------------------------------------------------------------------|
| **Generic**                     | Built-in general-purpose vertical, available out of the box         |
| **Parachutisme**                | DGAC regulations, technical manuals, safety procedures, training    |
| **Avocats / Notaires**          | Case law, statutes (Légifrance), contracts, legal deeds             |
| **Experts-comptables**          | Tax documents (BOFIP, CGI), accounting standards                    |
| **Knowledge Management PME**    | Capture and query internal company knowledge                        |
| **Intelligence Administrative** | Aggregate documents and scans and make them queryable               |

New verticals can be created by a super-admin, with custom prompts.

---

## Key Features

- **Flexible LLM backend** — compatible with any OpenAI-compatible API: run fully local (Docker Model Runner, Ollama,
  LM Studio, vLLM) or use any cloud provider (Mistral AI, OpenAI, Groq, Together.ai…); switched by config with zero
  code changes. Default recommendation: [Mistral AI](https://mistral.ai) (French company, EU-hosted, GDPR-compliant).
- **Local vector storage** — document embeddings are stored in a self-hosted [Qdrant](https://qdrant.tech) instance,
  never in a third-party cloud
- **Data sovereignty (by default)** — files, database, vectors and embeddings always stay on your infrastructure. The
  only **optional** external call is the LLM API (cloud providers only — fully avoidable with a local model).
- **Hybrid search** — dense (semantic) + sparse (lexical) via BGE-M3 and Qdrant, fused with RRF
- **Cross-encoder reranking** — BGE-Reranker-v2-M3 re-scores candidates after retrieval (enabled or disabled per
  workspace)
- **Query rewriting** — optional LLM pre-step to reformulate vague questions before retrieval
- **Multi-tenant** — each client gets an isolated workspace with its own RAG settings (chunking, number of passages,
  reranking) and LLM configuration; Qdrant payload filtering enforces strict data separation at the vector level
- **Multi-vertical** — pluggable business domains (legal, accounting…), each with dedicated prompts for answer
  generation and query rewriting
- **Async ingestion pipeline** — upload returns immediately; processing (extraction → chunking → embedding → indexing)
  happens in the background via ActiveMQ
- **Multi-format support** — PDFs, Word, PowerPoint, plain text, and more via Apache Tika
- **French-first** — BGE-M3 embeddings excel at French

---

## Architecture Overview

**RAG query pipeline:**

```
User question
 │
 ▼
LLM — query rewriting (optional) → reformulated question
 │
 ▼
BGE-M3 — embed question (dense + sparse)
 │
 ▼
Qdrant — hybrid search (RRF fusion) → candidates (30 by default)
 │
 ▼
BGE-Reranker-v2-M3 (TEI) — cross-encoder rescoring (optional) → top K (10 by default)
 │
 ▼
LLM — generate sourced answer (local or cloud)
```

The number of candidates, the top K and reranking are set per workspace. Without reranking, Qdrant returns the top K
passages directly.

**Infrastructure:**

```
Spring Boot 4 (REST API)
 ├── PostgreSQL 18     — metadata, workspaces, users
 ├── Qdrant 1.17       — vector store (hybrid dense + sparse)
 ├── BGE-M3 (FastAPI)  — embeddings server
 ├── TEI (HuggingFace) — cross-encoder reranker
 ├── ActiveMQ Artemis  — async ingestion queue
 ├── Apache Tika 3.3   — text extraction (including OCR)
 ├── Keycloak 26       — authentication (OAuth2/OIDC)
 └── LLM backend       — any OpenAI-compatible API (local or cloud)
```

---

## Tech Stack

| Layer            | Technology                                          |
|------------------|-----------------------------------------------------|
| Backend          | Spring Boot 4, Java 25, Virtual Threads             |
| Frontend         | Angular 21, PrimeNG, Signals                        |
| Vector DB        | Qdrant 1.17 (gRPC)                                  |
| Embeddings       | BGE-M3 via FastAPI + FlagEmbedding                  |
| Reranker         | BGE-Reranker-v2-M3 via HuggingFace TEI              |
| Relational DB    | PostgreSQL 18                                       |
| Message broker   | ActiveMQ Artemis                                    |
| Document parsing | Apache Tika Server 3.x                              |
| Auth             | Keycloak 26                                         |
| LLM (dev)        | Docker Model Runner + Llama 3.2 3B (`llama3.2:16k`) |
| LLM (prod)       | Configurable per workspace                          |

---

## Hardware Requirements

By default, `docker-compose-dev.yml` requests an **NVIDIA GPU** for two services — `docker compose up` will
**fail** on them without one:

| Service      | Why it needs NVIDIA by default                                                                               |
|--------------|--------------------------------------------------------------------------------------------------------------|
| `embeddings` | BGE-M3 (FastAPI) — Dockerfile installs PyTorch with CUDA 12.8 by default                                     |
| `reranker`   | BGE-Reranker-v2-M3 — the `ghcr.io/huggingface/text-embeddings-inference` Docker image requires an NVIDIA GPU |

This affects **any machine without an NVIDIA GPU, including Apple Silicon Macs** — Docker Desktop on macOS cannot pass
through the Metal GPU to a container. To run on such a machine, both services must be switched to CPU (slower); the
reranker can also simply be disabled. See
**[INSTALL-dev.md](INSTALL-dev.md#running-embeddings-and-reranker-on-cpu-no-nvidia-gpu)** for the exact steps.

All other services (PostgreSQL, Qdrant, ActiveMQ, Tika, Mailpit, Keycloak) are architecture-agnostic and need no GPU.

---

## Getting Started

See **[INSTALL-dev.md](INSTALL-dev.md)** for development setup. There is no production setup: the project has only been
run in a development environment (see [Status and known limitations](#status-and-known-limitations)).

Once the dev setup is complete, open [http://localhost:4200](http://localhost:4200) and log in with the seeded admin
account: `admin@rag-muffin.fr` / `admin` (see [INSTALL-dev.md](INSTALL-dev.md#first-admin-user)).

### Docker images

The backend and the frontend each have a Dockerfile. In development they run on the host: `docker-compose-dev.yml`
only starts the infrastructure services.

```bash
docker build -t rag-muffin-backend backend
docker build -t rag-muffin-frontend frontend
```

The backend image is configured through environment variables (for example `SPRING_DATASOURCE_URL` or
`APP_QDRANT_HOST`) and stores uploaded files in `/data/uploads`. The frontend image is built with the production
environment (`src/environments/environment.prod.ts`) and served by nginx.

---

## Status and known limitations

RAG-Muffin is no longer under active development. The limitations below are known and left as they are.

### Known limitations

- **No evaluation of retrieval quality** — there is no annotated question set and no Recall@k / MRR figures, so the
  gain from reranking and query rewriting is not measured
- **Single-turn chat** — one question, one answer: no conversation history, no streaming, and the answer is shown as
  plain text (the Markdown produced by the LLM is not rendered)
- **Database connection held during LLM calls** — the connection is not released while waiting for the LLM, so under
  load slow answers could exhaust the pool
- **Keycloak calls inside a database transaction** — when user creation is rolled back, the Keycloak account remains;
  it is reused if the creation is retried
- **No frontend tests** — only the backend is tested
- **No production setup** — the project has only been run in a development environment

### Ideas not implemented

- **Shared public corpora** — regulations and standards served across all workspaces of a vertical
- **PostgreSQL Row-Level Security** — database-level workspace isolation, in addition to the application checks
- **Workspace-aware logging** — `workspace_id` in every log line through SLF4J MDC
- **Email ingestion** — index `.eml` and `.msg` files alongside other documents
- **Accounting anomaly detection** — flag anomalies in accounting documents for the Experts-comptables vertical
- **Production deployment** — Traefik reverse proxy with automatic HTTPS
- **Monitoring** — Grafana, Prometheus and Loki

---

