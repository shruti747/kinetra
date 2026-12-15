import type {
  ActivitiesListResponse,
  ActivitySyncRequest,
  ActivitySyncResponse,
  AiFitnessAnalysisResponse,
  CyclingDemoApiResponse,
  LiveActivityStatusResponse,
} from '../types/api';
import { apiClient } from './apiClient';

export const activityService = {
  async syncActivity(
    payload: ActivitySyncRequest,
  ): Promise<ActivitySyncResponse> {
    const response = await apiClient.post<ActivitySyncResponse>(
      'activity_sync.php',
      payload,
    );
    return response.data;
  },

  async getMyActivities(params?: {
    page?: number;
    limit?: number;
  }): Promise<ActivitiesListResponse> {
    const response = await apiClient.get<ActivitiesListResponse>(
      'activities_get.php',
      {
        params: {
          page: params?.page ?? 1,
          limit: params?.limit ?? 20,
        },
      },
    );
    return response.data;
  },

  async getLiveStatus(
    signal?: AbortSignal,
  ): Promise<LiveActivityStatusResponse> {
    const response = await apiClient.get<LiveActivityStatusResponse>(
      'activity_live_status.php',
      { signal },
    );
    return response.data;
  },

  async getAiAnalysisHistory(): Promise<AiFitnessAnalysisResponse> {
    const response = await apiClient.get<AiFitnessAnalysisResponse>(
      'ai_fitness_analysis.php',
    );
    return response.data;
  },

  async generateAiAnalysis(payload?: {
    analysis_type?: 'weekly' | 'monthly' | 'comprehensive';
    sport_filter?: 'all' | 'walking';
    force_refresh?: boolean;
  }): Promise<AiFitnessAnalysisResponse> {
    const response = await apiClient.post<AiFitnessAnalysisResponse>(
      'ai_fitness_analysis.php',
      {
        analysis_type: payload?.analysis_type ?? 'comprehensive',
        sport_filter: payload?.sport_filter ?? 'walking',
        force_refresh: payload?.force_refresh ?? false,
      },
    );
    return response.data;
  },

  async getCyclingDemoAnalysis(
    analysisType: 'weekly' | 'monthly' | 'comprehensive' = 'comprehensive',
  ): Promise<CyclingDemoApiResponse> {
    const response = await apiClient.get<CyclingDemoApiResponse>(
      'ai_cycling_demo.php',
      { params: { analysis_type: analysisType } },
    );
    return response.data;
  },

  async getRunningDemoAnalysis(
    analysisType: 'weekly' | 'monthly' | 'comprehensive' = 'comprehensive',
  ): Promise<CyclingDemoApiResponse> {
    const response = await apiClient.get<CyclingDemoApiResponse>(
      'ai_running_demo.php',
      { params: { analysis_type: analysisType } },
    );
    return response.data;
  },
};
