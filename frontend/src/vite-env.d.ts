/// <reference types="vite/client" />

interface ImportMetaEnv {
  /** "true" liga a API simulada no navegador (ver src/lib/mockApi.ts). */
  readonly VITE_API_MOCK?: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}
