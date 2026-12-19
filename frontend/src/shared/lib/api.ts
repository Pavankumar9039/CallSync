const raw = (import.meta.env.VITE_API_BASE_URL as string | undefined) ?? ''

export const apiBase = raw.endsWith('/') ? raw.slice(0, -1) : raw
