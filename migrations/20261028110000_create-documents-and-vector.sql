-- Extension vector (pgvector)
CREATE EXTENSION IF NOT EXISTS vector;

-- Tabla documents
CREATE TABLE IF NOT EXISTS public.documents (
    id BIGSERIAL PRIMARY KEY,
    content TEXT NOT NULL,
    source TEXT NOT NULL DEFAULT 'manual',
    embedding vector(768) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- RLS (Row Level Security)
ALTER TABLE public.documents ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Permitir lectura general de documentos" ON public.documents;
CREATE POLICY "Permitir lectura general de documentos"
ON public.documents FOR SELECT
USING (true);

DROP POLICY IF EXISTS "Permitir insercion de documentos" ON public.documents;
CREATE POLICY "Permitir insercion de documentos"
ON public.documents FOR INSERT
WITH CHECK (true);

DROP POLICY IF EXISTS "Permitir eliminacion de documentos" ON public.documents;
CREATE POLICY "Permitir eliminacion de documentos"
ON public.documents FOR DELETE
USING (true);

GRANT ALL ON public.documents TO anon, authenticated;
GRANT USAGE, SELECT ON SEQUENCE public.documents_id_seq TO anon, authenticated;

-- Indice HNSW para busqueda rapida por similitud coseno
CREATE INDEX IF NOT EXISTS documents_embedding_hnsw_idx
ON public.documents
USING hnsw (embedding vector_cosine_ops);

-- Funcion match_documents para recuperacion RAG (768 dimensiones para Gemini text-embedding-004)
CREATE OR REPLACE FUNCTION public.match_documents(
    query_embedding vector(768),
    match_count INT DEFAULT 5,
    match_threshold DOUBLE PRECISION DEFAULT 0.0
)
RETURNS TABLE (
    id BIGINT,
    content TEXT,
    source TEXT,
    similarity DOUBLE PRECISION
)
LANGUAGE sql
STABLE
AS $$
    SELECT
        public.documents.id,
        public.documents.content,
        public.documents.source,
        1 - (public.documents.embedding <=> query_embedding) AS similarity
    FROM public.documents
    WHERE 1 - (public.documents.embedding <=> query_embedding) >= match_threshold
    ORDER BY public.documents.embedding <=> query_embedding
    LIMIT match_count;
$$;

GRANT EXECUTE ON FUNCTION public.match_documents(vector, INT, DOUBLE PRECISION) TO anon, authenticated;
