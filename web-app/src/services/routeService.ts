import type {
  BaseApiResponse,
  DirectionsProxyRequest,
  DirectionsProxyResponse,
  GeocodeResponse,
  SavedRouteSyncRequest,
  SavedRoutesListResponse,
} from '../types/api';
import { apiClient } from './apiClient';

export const routeService = {
  async getDirections(
    payload: DirectionsProxyRequest,
  ): Promise<DirectionsProxyResponse> {
    const response = await apiClient.post<DirectionsProxyResponse>(
      'route_directions.php',
      payload,
    );
    return response.data;
  },

  async searchPlaces(params: {
    q: string;
    lat?: number;
    lon?: number;
    limit?: number;
  }): Promise<GeocodeResponse> {
    const response = await apiClient.get<GeocodeResponse>('route_geocode.php', {
      params: {
        q: params.q,
        lat: params.lat,
        lon: params.lon,
        limit: params.limit ?? 6,
      },
    });
    return response.data;
  },

  async getSavedRoutes(): Promise<SavedRoutesListResponse> {
    const response = await apiClient.get<SavedRoutesListResponse>('routes_sync.php');
    return response.data;
  },

  async syncSavedRoute(
    payload: SavedRouteSyncRequest,
  ): Promise<BaseApiResponse> {
    const response = await apiClient.post<BaseApiResponse>(
      'routes_sync.php',
      payload,
    );
    return response.data;
  },
};
