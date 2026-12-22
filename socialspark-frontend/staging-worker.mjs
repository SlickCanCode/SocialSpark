import nextWorker from './.open-next/worker.js';

function isBackendPath(path) {
  return path.startsWith('/api/v1/') ||
    path === '/oauth2/authorization/google' ||
    path === '/login/oauth2/code/google' ||
    path === '/oauth2/meta/callback';
}

const stagingWorker = {
  async fetch(request, env, ctx) {
    const url = new URL(request.url);
    if (!isBackendPath(url.pathname)) return nextWorker.fetch(request, env, ctx);

    let upstream;
    try {
      upstream = new URL(env.STAGING_API_ORIGIN);
      if (upstream.protocol !== 'https:' || upstream.origin !== env.STAGING_API_ORIGIN) throw new Error();
    } catch {
      return new Response('The staging API origin is unavailable.', { status: 503 });
    }

    upstream.pathname = url.pathname;
    upstream.search = url.search;
    const headers = new Headers(request.headers);
    headers.delete('host');
    headers.delete('forwarded');
    headers.delete('x-forwarded-host');
    headers.delete('x-forwarded-proto');
    headers.delete('x-forwarded-port');
    const response = await fetch(upstream, {
      method: request.method,
      headers,
      body: request.body,
      redirect: 'manual',
      cache: 'no-store',
    });
    const forwarded = new Response(response.body, response);
    forwarded.headers.set('Cache-Control', 'no-store');
    return forwarded;
  },
};

export default stagingWorker;
