/// <reference types="vite/client" />

interface ImportMetaEnv {
  /** Endereço da API. Vazio em desenvolvimento (usa /api pelo Vite); no site publicado, o back-end local. */
  readonly VITE_API_URL?: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}
