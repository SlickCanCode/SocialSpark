/*
  Authentication endpoints (/api/v1/auth/* and Google OAuth entry).
*/

import { apiRequest, BACKEND_ORIGIN, clearCsrfToken } from '@/lib/http';
import type {
  AuthAccountMetadata,
  LoginRequest,
  RegisterRequest,
} from '@/types';

export async function registerAccount(
  payload: RegisterRequest
): Promise<AuthAccountMetadata> {
  const result = await apiRequest<AuthAccountMetadata>('/auth/register', {
    method: 'POST',
    body: payload,
  });
  clearCsrfToken();
  return result;
}

export async function loginAccount(
  payload: LoginRequest
): Promise<AuthAccountMetadata> {
  const result = await apiRequest<AuthAccountMetadata>('/auth/login', {
    method: 'POST',
    body: payload,
  });
  clearCsrfToken();
  return result;
}

export async function refreshSession(): Promise<AuthAccountMetadata> {
  const result = await apiRequest<AuthAccountMetadata>('/auth/refresh', {
    method: 'POST',
    skipAuthRefresh: true,
  });
  clearCsrfToken();
  return result;
}

export async function logoutAccount(): Promise<void> {
  try {
    await apiRequest<void>('/auth/logout', {
      method: 'POST',
      skipAuthRefresh: true,
    });
  } finally {
    clearCsrfToken();
  }
}

export async function isGoogleSignInAvailable(): Promise<boolean> {
  const providers = await apiRequest<{ google: boolean }>('/auth/providers', { skipAuthRefresh: true });
  return providers.google;
}

export function getGoogleOAuthUrl(): string {
  return `${BACKEND_ORIGIN}/oauth2/authorization/google`;
}
