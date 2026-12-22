import { PHASE_PRODUCTION_BUILD } from 'next/constants.js';

/** @type {import('next').NextConfig} */
const nextConfig = {
  turbopack: {
    root: import.meta.dirname,
  },
};

export default function configure(phase) {
  if (phase === PHASE_PRODUCTION_BUILD) {
    const value = process.env.NEXT_PUBLIC_API_URL;
    let api;
    try {
      api = new URL(value);
    } catch {
      throw new Error('Set NEXT_PUBLIC_API_URL to the backend origin before building.');
    }
    const localHttp = api.protocol === 'http:' && ['localhost', '127.0.0.1', '[::1]'].includes(api.hostname);
    if ((!localHttp && api.protocol !== 'https:') || api.username || api.password
        || api.pathname !== '/' || api.search || api.hash) {
      throw new Error('NEXT_PUBLIC_API_URL must be an HTTPS origin (HTTP is allowed for local builds).');
    }
  }
  return nextConfig;
}
