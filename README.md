# AI Document Q&A (RAG)

Upload a PDF or text document, ask questions about it in plain English, and get
answers **with citations** — the exact passages the answer came from, with relevance scores.

Built with **Java 17, Spring Boot 3, Spring Data JPA, PostgreSQL, Docker**, and a
built-in web UI for demos. It runs **fully offline with no API key** by default, and
can optionally plug into an OpenAI-compatible provider for semantic embeddings and
LLM-synthesized answers.

![stack](https://img.shields.io/badge/Java-17-orange) ![stack](https://img.shields.io/badge/Spring%20Boot-3.3-green) ![stack](https://img.shields.io/badge/Docker-ready-blue)

## Try it in 1 minute

```bash
docker compose up --build
```

Then open **http://localhost:8080**, upload a PDF/txt/md file, and ask a question.

No Docker? With Java 17 + Maven installed, it also runs with zero setup
(in-memory H2 database):

```bash
mvn spring-boot:run
# open http://localhost:8080
```

## How it works (RAG pipeline)

```mermaid
flowchart LR
    U[Upload PDF/txt/md] --> E[Extract text<br/>Apache PDFBox]
    E --> C[Chunk<br/>~800 chars, 150 overlap]
    C --> V[Embed each chunk]
    V --> DB[(PostgreSQL / H2<br/>documents + chunks)]
    Q[Question] --> QV[Embed question]
    QV --> R[Cosine-similarity<br/>retrieval, top 4]
    DB --> R
    R --> A[Answer + citations]
```

1. **Extract** — PDF text via Apache PDFBox; `.txt`/`.md` read directly.
2. **Chunk** — text is split into ~800-character chunks with ~150 characters of
   overlap, preferring paragraph/sentence boundaries, so facts that straddle a
   boundary still appear whole in at least one chunk.
3. **Embed** — each chunk becomes a numeric vector (see modes below) and is
   stored with the chunk in the database.
4. **Retrieve** — the question is embedded the same way; chunks are ranked by
   cosine similarity and the top 4 are kept.
5. **Answer** — an answer is built **only** from those retrieved chunks and
   returned with citations (chunk index, relevance score, excerpt), so every
   answer can be verified against the source.

## Two modes: offline by default, provider optional

| | Offline (default, no key) | Provider (`AI_API_KEY` set) |
|---|---|---|
| Embeddings | Local TF-weighted feature hashing (512-dim) | OpenAI-compatible `/embeddings` (semantic) |
| Answer | **Extractive** — best-matching sentences, quoted verbatim | LLM-synthesized from retrieved chunks, with `[chunk N]` citations |
| Network | None | Calls your configured provider |
| `answerMode` in response | `"extractive"` | `"llm"` |

The offline embedding is honest about what it is: it matches shared words and
phrases, not deep meaning — great for keyword-style questions, weaker on
paraphrases. The `EmbeddingService` interface makes the provider a drop-in swap,
and each document records which model embedded it.

To enable the provider, copy `.env.example` to `.env` and set:

```bash
AI_API_KEY=sk-...
AI_BASE_URL=https://api.openai.com/v1
AI_EMBEDDING_MODEL=text-embedding-3-small
AI_CHAT_MODEL=gpt-4o-mini
```

> Note: documents embedded with one model can't be queried with another
> (different vector dimensions). Re-upload after switching modes.

## API

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/documents` | Upload a file (multipart field `file`: .pdf/.txt/.md, ≤10 MB) |
| `GET` | `/api/documents` | List documents |
| `GET` | `/api/documents/{id}` | Get one document |
| `DELETE` | `/api/documents/{id}` | Delete a document and its chunks |
| `POST` | `/api/documents/{id}/ask` | Ask a question, get a cited answer |

```bash
# Upload
curl -F "file=@handbook.pdf" http://localhost:8080/api/documents

# Ask
curl -X POST http://localhost:8080/api/documents/1/ask \
  -H "Content-Type: application/json" \
  -d '{"question":"How many vacation days do employees receive?"}'
```

Response:

```json
{
  "documentId": 1,
  "question": "How many vacation days do employees receive?",
  "answer": "Employees receive 20 days of paid vacation per year.",
  "answerMode": "extractive",
  "citations": [
    { "chunkIndex": 0, "score": 0.412, "excerpt": "Company Handbook. Employees receive 20 days..." }
  ]
}
```

Errors are JSON too: `{"error":"not_found","message":"Document 99 not found"}`.

## Project structure

```
src/main/java/com/chaaru/docqa/
├── controller/   REST endpoints + error handling
├── service/      TextExtractor, ChunkingService, EmbeddingService (local + provider),
│                 RetrievalService (cosine ranking), AnswerService, DocumentService
├── model/        DocumentEntity, ChunkEntity (JPA)
├── repository/   Spring Data JPA repositories
├── dto/          Request/response records
└── config/       AI provider configuration (offline vs provider bean selection)
src/main/resources/static/index.html   Built-in demo UI
```

## Tests

```bash
mvn test
```

Unit tests cover chunking (size/overlap/boundaries), embedding determinism and
retrieval ranking, and extractive answer/citation logic. Integration tests run
the full HTTP flow against H2: upload txt → ask → cited answer, upload a
generated PDF → ask, list/get/delete, and validation/error cases.

## Design decisions (interview talking points)

- **Why chunk with overlap?** Retrieval works on chunks, not whole documents.
  Overlap prevents a key sentence from being split across two chunks and lost.
- **Why citations with scores?** Trust. Users (and interviewers) can verify the
  answer against the source passage instead of taking the model's word for it.
- **Why an offline default?** The demo works anywhere with no key, no cost, and
  no data leaving the machine. The provider path is an interface swap, not a rewrite.
- **Why store embeddings as JSON in the relational DB?** Simple and portable for
  a portfolio-scale corpus. At production scale I'd move to pgvector (PostgreSQL
  already in the stack) with an ANN index instead of in-memory cosine ranking.
- **Failure honesty:** if nothing relevant is retrieved, the API says so instead
  of hallucinating; `answerMode` always discloses extractive vs LLM answers.

## Roadmap / next steps

- pgvector + HNSW index for large corpora; per-user documents with JWT auth
- Streaming LLM answers (SSE), conversation history per document
- OCR for scanned PDFs, DOCX support, page numbers in citations
- Deploy publicly (app + managed PostgreSQL) with rate limiting on upload/ask
- Evaluation set: fixed Q&A pairs per document to measure retrieval quality
  when swapping embedding models

## Author

**Chaaru Prathikshaa** — Software Engineer (Java backend & microservices),
previously Zomato, currently Accenture. This project combines production backend
engineering (Spring Boot, JPA, Docker, CI, tests) with applied AI (RAG retrieval,
embeddings, grounded answers).
