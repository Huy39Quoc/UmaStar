"use client";

import { apiRequest } from "@/lib/api/client";
import { useAuthStore } from "@/lib/stores/auth-store";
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

export const authApi = {
  async login(payload: LoginRequest): Promise<AuthResponse> {
    const data = await apiRequest<AuthResponse>("/auth/login", {
      method: "POST",
      body: payload,
      isPublic: true,
    });
    useAuthStore.getState().setSession(data);
    return data;
  },

  async register(payload: RegisterRequest): Promise<RegisterResponse> {
    return apiRequest<RegisterResponse>("/auth/register", {
      method: "POST",
      body: payload,
      isPublic: true,
    });
  },

  async logout(): Promise<void> {
    const refreshToken = useAuthStore.getState().refreshToken;
    try {
      if (refreshToken) {
        await apiRequest<void>("/auth/logout", {
          method: "POST",
          body: { refreshToken },
          isPublic: true,
        });
      }
    } finally {
      useAuthStore.getState().clearSession();
    }
  },

  async logoutAll(): Promise<void> {
    try {
      await apiRequest<void>("/auth/logout-all", {
        method: "POST",
      });
    } finally {
      useAuthStore.getState().clearSession();
    }
  },

  async forgotPassword(payload: ForgotPasswordRequest): Promise<MessageResponse> {
    return apiRequest<MessageResponse>("/auth/forgot-password", {
      method: "POST",
      body: payload,
      isPublic: true,
    });
  },

  async resetPassword(payload: ResetPasswordRequest): Promise<void> {
    return apiRequest<void>("/auth/reset-password", {
      method: "POST",
      body: payload,
      isPublic: true,
    });
  },

  async changePassword(payload: ChangePasswordRequest): Promise<void> {
    await apiRequest<void>("/auth/change-password", {
      method: "POST",
      body: payload,
    });
    useAuthStore.getState().clearSession();
  },

  async getProfile(): Promise<UserProfile> {
    return apiRequest<UserProfile>("/profile", { method: "GET" });
  },

  async updateProfile(payload: UpdateProfileRequest): Promise<UserProfile> {
    const updated = await apiRequest<UserProfile>("/profile", {
      method: "PUT",
      body: payload,
    });
    useAuthStore.getState().setUser({
      id: updated.id,
      fullName: updated.fullName,
      email: updated.email,
      role: updated.role,
    });
    return updated;
  },
};
