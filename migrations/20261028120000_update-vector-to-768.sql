-- Migración 2: Ajustar dimensión de vector a 768 para Google Gemini text-embedding-004
DROP INDEX IF EXISTS documents_embedding_hnsw_idx;

-- Ajustar tipo de columna a vector(768)
ALTER TABLE public.documents ALTER COLUMN embedding TYPE vector(768);

-- Recrear índice HNSW para 768 dimensiones
CREATE INDEX IF NOT EXISTS documents_embedding_hnsw_idx
ON public.documents
USING hnsw (embedding vector_cosine_ops);

-- Actualizar función match_documents para aceptar vector(768)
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
