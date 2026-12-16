const { expect } = require('chai');
const axios = require('axios');
const env = require('../../config/env');
const { createApiClient } = require('../../utilities/apiClient');
const { registerAndLoginSyntheticUser } = require('../../utilities/testAuthHelper');

describe('Local Python AI Fitness Intelligence Suite (AI-001 to AI-016)', function () {
  this.timeout(25000);
  let client = null;
  let aiUp = false;

  before(async function () {
    const u = await registerAndLoginSyntheticUser('ai');
    client = createApiClient(u.token);
    try {
      const h = await axios.get(`${env.aiServiceUrl}/health`, { timeout: 2000, validateStatus: () => true });
      aiUp = h.status === 200;
    } catch (_) {
      aiUp = false;
    }
  });

  it('AI-001: Python /health confirms local-python-ml with external_ai=none', async function () {
    if (!aiUp) this.skip();
    const h = await axios.get(`${env.aiServiceUrl}/health`);
    expect(h.status).to.equal(200);
    expect(h.data.engine).to.equal('local-python-ml');
    expect(h.data.external_ai).to.equal('none');
  });

  it('AI-002: PHP ai_cycling_demo.php returns CYCLING DEMO ANALYSIS without API key', async function () {
    if (!aiUp) this.skip();
    const r = await client.get('/ai_cycling_demo.php?analysis_type=comprehensive');
    expect(r.status).to.equal(200);
    expect(r.data.success).to.equal(true);
    expect(r.data.demo.demo_title).to.equal('CYCLING DEMO ANALYSIS');
    expect(r.data.demo.overview.total_distance_km).to.equal(210);
  });

  it('AI-003: PHP ai_running_demo.php returns RUNNING DEMO ANALYSIS without API key', async function () {
    if (!aiUp) this.skip();
    const r = await client.get('/ai_running_demo.php?analysis_type=comprehensive');
    expect(r.status).to.equal(200);
    expect(r.data.success).to.equal(true);
    expect(r.data.demo.demo_title).to.equal('RUNNING DEMO ANALYSIS');
    expect(r.data.demo.overview.total_distance_km).to.equal(84);
  });

  it('AI-004: Cycling demo uses Scikit-learn ML model (kinetra-python-ml-v1)', async function () {
    if (!aiUp) this.skip();
    const r = await client.get('/ai_cycling_demo.php');
    expect(r.data.demo.analysis.model_used).to.equal('kinetra-python-ml-v1');
  });

  it('AI-005: Running demo uses Scikit-learn ML model (kinetra-python-ml-v1)', async function () {
    if (!aiUp) this.skip();
    const r = await client.get('/ai_running_demo.php');
    expect(r.data.demo.analysis.model_used).to.equal('kinetra-python-ml-v1');
  });

  it('AI-006: Demo responses include explicit DEMO DATA – NOT REAL USER ACTIVITY disclaimer', async function () {
    if (!aiUp) this.skip();
    const r = await client.get('/ai_cycling_demo.php');
    expect(r.data.demo.demo_disclaimer).to.include('DEMO DATA');
  });

  it('AI-007: Cycling and Running demo calls do NOT insert into user real activities', async function () {
    if (!aiUp) this.skip();
    await client.get('/ai_cycling_demo.php');
    await client.get('/ai_running_demo.php');
    const acts = await client.get('/activities_get.php');
    expect(acts.data.activities.length).to.equal(0);
  });

  it('AI-008: Walking real analysis on empty history returns insufficient sufficiency honestly', async function () {
    if (!aiUp) this.skip();
    const r = await client.post('/ai_fitness_analysis.php', { analysis_type: 'comprehensive', sport_filter: 'walking' });
    expect(r.status).to.equal(200);
    expect(r.data.data_source).to.equal('REAL USER DATA');
    expect(r.data.analysis.data_sufficiency).to.equal('insufficient');
  });

  it('AI-009: Walking real analysis handles missing heart rate without inventing BPM', async function () {
    if (!aiUp) this.skip();
    const r = await client.post('/ai_fitness_analysis.php', { analysis_type: 'weekly', sport_filter: 'walking' });
    expect(r.status).to.equal(200);
    expect(r.data.analysis.heart_rate_insights).to.include('No historical heart-rate readings');
  });

  it('AI-010: Second identical Walking real analysis hits cache (cached=true)', async function () {
    if (!aiUp) this.skip();
    const r = await client.post('/ai_fitness_analysis.php', { analysis_type: 'comprehensive', sport_filter: 'walking', force_refresh: false });
    expect(r.status).to.equal(200);
    expect(r.data.cached).to.equal(true);
  });

  it('AI-011: Force refresh bypasses cache cleanly', async function () {
    if (!aiUp) this.skip();
    const r = await client.post('/ai_fitness_analysis.php', { analysis_type: 'comprehensive', sport_filter: 'walking', force_refresh: true });
    expect(r.status).to.equal(200);
    expect(r.data.cached).to.equal(false);
  });

  it('AI-012: GET /ai_fitness_analysis.php returns saved user analysis history', async function () {
    if (!aiUp) this.skip();
    const r = await client.get('/ai_fitness_analysis.php');
    expect(r.status).to.equal(200);
    expect(r.data.history.length).to.be.greaterThan(0);
  });

  it('AI-013: Cycling demo supports analysis_type=weekly', async function () {
    if (!aiUp) this.skip();
    const r = await client.get('/ai_cycling_demo.php?analysis_type=weekly');
    expect(r.data.demo.analysis.analysis_type).to.equal('weekly');
  });

  it('AI-014: Running demo supports analysis_type=monthly', async function () {
    if (!aiUp) this.skip();
    const r = await client.get('/ai_running_demo.php?analysis_type=monthly');
    expect(r.data.demo.analysis.analysis_type).to.equal('monthly');
  });

  it('AI-015: No Gemini references appear in AI demo or real analysis payloads', async function () {
    if (!aiUp) this.skip();
    const r = await client.get('/ai_cycling_demo.php');
    expect(JSON.stringify(r.data).toLowerCase()).to.not.include('gemini');
  });

  it('AI-016: Syncing a real walk updates Walking real analysis metrics', async function () {
    if (!aiUp) this.skip();
    await client.post('/activity_sync.php', {
      client_session_id: `qa_ai_${Date.now()}`,
      activity_type: 'walking',
      distance_km: 3.0,
      duration_seconds: 2100,
      source: 'gps_estimate',
      activity_date: new Date().toISOString().slice(0, 19).replace('T', ' '),
    });
    const r = await client.post('/ai_fitness_analysis.php', { analysis_type: 'comprehensive', sport_filter: 'walking', force_refresh: true });
    expect(r.status).to.equal(200);
    expect(r.data.analysis.analyzed_data_summary.total_weekly_km).to.be.at.least(3);
  });
});
