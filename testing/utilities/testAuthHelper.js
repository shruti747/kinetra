const { createApiClient } = require('./apiClient');

async function registerAndLoginSyntheticUser(prefix = 'qa') {
  const unique = `${prefix}_${Date.now()}_${Math.floor(Math.random() * 10000)}`;
  const email = `${unique}@kinetra.test`;
  const password = 'QaTestPassword@2026';
  const client = createApiClient();
  const res = await client.post('/register.php', {
    name: `QA User ${unique}`,
    email,
    password,
    device_label: 'qa-automated-suite',
  });
  return {
    email,
    password,
    status: res.status,
    token: res.data?.token || null,
    user: res.data?.user || null,
  };
}

module.exports = { registerAndLoginSyntheticUser };
