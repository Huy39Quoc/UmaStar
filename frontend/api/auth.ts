"use client";

import { apiRequest } from "@/api/client";
import type { MessageResponse } from "@/types/api";
import type {
  AuthResponse,
  ChangePasswordRequest,
  ForgotPasswordRequest,
  LoginRequest,
  RegisterRequest,
  RegisterResponse,
  ResetPasswordRequest,
  UpdateProfileRequest,
  UserProfile,
} from "@/types/domain";

/** Raw HTTP endpoints for Authentication & Profile (P0). */
export const authApi = {
  login(payload: LoginRequest): Promise<AuthResponse> {
    return apiRequest<AuthResponse>("/auth/login", {
      method: "POST",
      body: payload,
      isPublic: true,
    });
  },

  register(payload: RegisterRequest): Promise<RegisterResponse> {
    return apiRequest<RegisterResponse>("/auth/register", {
      method: "POST",
      body: payload,
      isPublic: true,
    });
  },

  logout(refreshToken: string): Promise<void> {
    return apiRequest<void>("/auth/logout", {
      method: "POST",
      body: { refreshToken },
      isPublic: true,
    });
  },

  logoutAll(): Promise<void> {
    return apiRequest<void>("/auth/logout-all", {
      method: "POST",
    });
  },

  forgotPassword(payload: ForgotPasswordRequest): Promise<MessageResponse> {
    return apiRequest<MessageResponse>("/auth/forgot-password", {
      method: "POST",
      body: payload,
      isPublic: true,
    });
  },

  resetPassword(payload: ResetPasswordRequest): Promise<void> {
    return apiRequest<void>("/auth/reset-password", {
      method: "POST",
      body: payload,
      isPublic: true,
    });
  },

  changePassword(payload: ChangePasswordRequest): Promise<void> {
    return apiRequest<void>("/auth/change-password", {
      method: "POST",
      body: payload,
    });
  },

  getProfile(): Promise<UserProfile> {
    return apiRequest<UserProfile>("/profile", { method: "GET" });
  },

  updateProfile(payload: UpdateProfileRequest): Promise<UserProfile> {
    return apiRequest<UserProfile>("/profile", {
      method: "PUT",
      body: payload,
    });
  },
};
