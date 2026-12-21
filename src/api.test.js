import assert from 'node:assert/strict';
import test from 'node:test';
import { apiRequest, setCurrentAccessToken } from './api.js';

test('does not send an expired access token to refresh or sign-in endpoints', async () => {
  const originalFetch = globalThis.fetch;
  const requests = [];
  globalThis.fetch = async (url, options) => {
    requests.push({ url, options });
    return new Response(JSON.stringify({ accessToken: 'new-access-token' }), {
      status: 200,
      headers: { 'Content-Type': 'application/json' }
    });
  };

  try {
    setCurrentAccessToken('expired-access-token');
    await apiRequest('/auth/refresh', { method: 'POST' });
    await apiRequest('/auth/login', { method: 'POST', body: { email: 'user@example.com', password: 'password' } });

    assert.equal(requests.length, 2);
    for (const { options } of requests) {
      assert.equal(options.headers.has('Authorization'), false);
      assert.equal(options.credentials, 'include');
    }
  } finally {
    setCurrentAccessToken(null);
    globalThis.fetch = originalFetch;
  }
});

test('attaches the access token to protected API requests', async () => {
  const originalFetch = globalThis.fetch;
  let requestOptions;
  globalThis.fetch = async (_url, options) => {
    requestOptions = options;
    return new Response(JSON.stringify({ items: [] }), {
      status: 200,
      headers: { 'Content-Type': 'application/json' }
    });
  };

  try {
    setCurrentAccessToken('valid-access-token');
    await apiRequest('/calculations');
    assert.equal(requestOptions.headers.get('Authorization'), 'Bearer valid-access-token');
  } finally {
    setCurrentAccessToken(null);
    globalThis.fetch = originalFetch;
  }
});
