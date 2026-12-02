-- =========================================================================
-- CONFIGURACIÓN RAG (pgvector) PARA SUPABASE - LIBRERÍA GODZILA
-- Ejecutar en: Supabase Dashboard -> SQL Editor -> New query
-- =========================================================================

-- 1. Habilitar extensión pgvector
CREATE EXTENSION IF NOT EXISTS vector;

-- 2. Tabla de documentos vectoriales (768 dimensiones - gemini-embedding-001)
CREATE TABLE IF NOT EXISTS public.documents (
    id BIGSERIAL PRIMARY KEY,
    content TEXT NOT NULL,
    source TEXT NOT NULL DEFAULT 'manual',
    embedding vector(768) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 3. Seguridad RLS y permisos
ALTER TABLE public.documents ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Permitir lectura general de documentos" ON public.documents;
CREATE POLICY "Permitir lectura general de documentos"
    ON public.documents FOR SELECT USING (true);

DROP POLICY IF EXISTS "Permitir insercion de documentos" ON public.documents;
CREATE POLICY "Permitir insercion de documentos"
    ON public.documents FOR INSERT WITH CHECK (true);

DROP POLICY IF EXISTS "Permitir eliminacion de documentos" ON public.documents;
CREATE POLICY "Permitir eliminacion de documentos"
    ON public.documents FOR DELETE USING (true);

GRANT ALL ON public.documents TO anon, authenticated, service_role;
GRANT USAGE, SELECT ON SEQUENCE public.documents_id_seq TO anon, authenticated, service_role;

-- 4. Índice HNSW para búsqueda vectorial rápida por similitud coseno
CREATE INDEX IF NOT EXISTS documents_embedding_hnsw_idx
    ON public.documents USING hnsw (embedding vector_cosine_ops);

-- 5. Función RPC match_documents para búsqueda semántica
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

GRANT EXECUTE ON FUNCTION public.match_documents(vector, INT, DOUBLE PRECISION) TO anon, authenticated, service_role;
