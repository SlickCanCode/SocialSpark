import { PHASE_PRODUCTION_BUILD } from 'next/constants.js';

/** @type {import('next').NextConfig} */
const nextConfig = {
  turbopack: {
    root: import.meta.dirname,
  },
};

export default function configure(phase) {
  const railwayApi = process.env.RAILWAY_API_ORIGIN;
  if (railwayApi) {
    const origin = new URL(railwayApi);
    if (origin.origin !== railwayApi || !["http:", "https:"].includes(origin.protocol)) {
      throw new Error("RAILWAY_API_ORIGIN must be an HTTP(S) origin without a trailing slash.");
    }
    return configurePublicOrigin(phase, {
      ...nextConfig,
      experimental: { proxyTimeout: 50_000 },
      async rewrites() {
        return ["/api/v1/:path*", "/oauth2/authorization/google", "/login/oauth2/code/google", "/oauth2/meta/callback"]
          .map(source => ({ source, destination: railwayApi + source }));
      },
    });
  }
  return configurePublicOrigin(phase, nextConfig);
}

function configurePublicOrigin(phase, config) {
  if (phase === PHASE_PRODUCTION_BUILD) {
    const value = process.env.NEXT_PUBLIC_API_URL;
    let api;
    try {
      api = new URL(value);
    } catch {
      throw new Error('Set NEXT_PUBLIC_API_URL to the public API origin before building.');
    }
    const localHttp = api.protocol === 'http:' && ['localhost', '127.0.0.1', '[::1]'].includes(api.hostname);
    if ((!localHttp && api.protocol !== 'https:') || api.username || api.password
        || api.pathname !== '/' || api.search || api.hash) {
      throw new Error('NEXT_PUBLIC_API_URL must be an HTTPS origin (HTTP is allowed for local builds).');
    }
  }
  return config;
}
