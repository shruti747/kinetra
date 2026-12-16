const axios = require('axios');
const env = require('../config/env');

function createApiClient(token = null) {
  const headers = { 'Content-Type': 'application/json', Accept: 'application/json' };
  if (token) {
    headers.Authorization = `Bearer ${token}`;
    headers['X-Auth-Token'] = token;
  }
  return axios.create({
    baseURL: env.apiBaseUrl,
    timeout: env.timeoutMs,
    headers,
    validateStatus: () => true,
  });
}

function createAiClient(internalToken = env.aiInternalToken) {
  const headers = { 'Content-Type': 'application/json', Accept: 'application/json' };
  if (internalToken) {
    headers['X-Internal-Service-Token'] = internalToken;
  }
  return axios.create({
    baseURL: env.aiServiceUrl,
    timeout: env.timeoutMs,
    headers,
    validateStatus: () => true,
  });
}

module.exports = { createApiClient, createAiClient };
