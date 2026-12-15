import type {
  AppearanceResponse,
  AppearanceUpdateRequest,
  BaseApiResponse,
  MarkReadRequest,
  NotificationListResponse,
  ProfileResponse,
  ProfileUpdateRequest,
} from '../types/api';
import { apiClient } from './apiClient';

export const profileService = {
  async getProfile(userId: number): Promise<ProfileResponse> {
    const response = await apiClient.get<ProfileResponse>('profile_get.php', {
      params: { user_id: userId },
    });
    return response.data;
  },

  async updateProfile(payload: ProfileUpdateRequest): Promise<ProfileResponse> {
    const response = await apiClient.post<ProfileResponse>(
      'profile_update.php',
      payload,
    );
    return response.data;
  },

  async getNotifications(userId: number): Promise<NotificationListResponse> {
    const response = await apiClient.get<NotificationListResponse>(
      'notifications_get.php',
      { params: { user_id: userId } },
    );
    return response.data;
  },

  async markNotificationRead(payload: MarkReadRequest): Promise<BaseApiResponse> {
    const response = await apiClient.post<BaseApiResponse>(
      'notifications_mark_read.php',
      payload,
    );
    return response.data;
  },

  async getAppearance(userId: number): Promise<AppearanceResponse> {
    const response = await apiClient.get<AppearanceResponse>(
      'appearance_get.php',
      { params: { user_id: userId } },
    );
    return response.data;
  },

  async updateAppearance(
    payload: AppearanceUpdateRequest,
  ): Promise<AppearanceResponse> {
    const response = await apiClient.post<AppearanceResponse>(
      'appearance_update.php',
      payload,
    );
    return response.data;
  },
};
