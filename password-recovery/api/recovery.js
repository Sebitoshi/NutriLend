const paths = new Map([
  ['request', '/auth/password/forgot'],
  ['reset', '/auth/password/reset'],
]);

export default async function handler(request, response) {
  response.setHeader('Cache-Control', 'no-store');
  if (request.method !== 'POST') {
    response.setHeader('Allow', 'POST');
    return response.status(405).end();
  }
  if (!request.headers['content-type']?.startsWith('application/json')) {
    return response.status(415).end();
  }

  const { action, email, token, password } = request.body ?? {};
  const path = paths.get(action);
  if (!path || (action === 'request' && (typeof email !== 'string' || email.length > 254))
      || (action === 'reset' && (typeof token !== 'string' || token.length !== 43
        || typeof password !== 'string' || password.length > 72))) {
    return response.status(400).end();
  }

  try {
    const api = process.env.NUTRILENS_API_ORIGIN || 'https://nutrilens-0x37.onrender.com';
    const payload = action === 'request' ? { email } : { token, password };
    const result = await fetch(new URL(path, api), {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify(payload),
      redirect: 'error',
      signal: AbortSignal.timeout(45000),
    });
    const status = [202, 204, 400, 429].includes(result.status) ? result.status : 503;
    return response.status(status).end();
  } catch {
    return response.status(503).end();
  }
}
