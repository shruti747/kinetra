import type {
  BaseApiResponse,
  GoogleAuthRequest,
  LoginRequest,
  LoginResponse,
  ProfileResponse,
  RegisterRequest,
  SetPasswordRequest,
} from '../types/api';
import { getDeviceLabel } from '../utils/storage';
import { apiClient } from './apiClient';

export const authService = {
  async login(payload: LoginRequest): Promise<LoginResponse> {
    const response = await apiClient.post<LoginResponse>(
      'login.php',
      {
        email: payload.email.trim().toLowerCase(),
        password: payload.password,
        device_label: payload.device_label ?? getDeviceLabel(),
      },
      { skipAuth: true, suppressUnauthorized: true },
    );
    return response.data;
  },

  async register(payload: RegisterRequest): Promise<LoginResponse> {
    const response = await apiClient.post<LoginResponse>(
      'register.php',
      {
        name: payload.name.trim(),
        email: payload.email.trim().toLowerCase(),
        password: payload.password,
        device_label: payload.device_label ?? getDeviceLabel(),
      },
      { skipAuth: true, suppressUnauthorized: true },
    );
    return response.data;
  },

  async loginWithGoogle(payload: GoogleAuthRequest): Promise<LoginResponse> {
    const response = await apiClient.post<LoginResponse>(
      'google_auth.php',
      {
        id_token: payload.id_token,
        device_label: payload.device_label ?? getDeviceLabel(),
      },
      { skipAuth: true, suppressUnauthorized: true },
    );
    return response.data;
  },

  async setPassword(payload: SetPasswordRequest): Promise<ProfileResponse> {
    const response = await apiClient.post<ProfileResponse>(
      'set_password.php',
      {
        google_id_token: payload.google_id_token,
        new_password: payload.new_password,
        confirm_password: payload.confirm_password,
      },
    );
    return response.data;
  },

  async validateSession(signal?: AbortSignal): Promise<ProfileResponse> {
    const response = await apiClient.get<ProfileResponse>('session_validate.php', {
      signal,
    });
    return response.data;
  },

  async logout(): Promise<BaseApiResponse> {
    const response = await apiClient.post<BaseApiResponse>(
      'logout.php',
      {},
      { suppressUnauthorized: true },
    );
    return response.data;
  },
};
