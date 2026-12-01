"use client";

import { authApi } from "@/api/auth";
import { ApiError } from "@/api/client";
import { MOCK_USERS } from "@/const";
import { APP_CONFIG } from "@/lib/config";
import { useAuthStore } from "@/stores/auth-store";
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

function buildMockSession(profile: UserProfile): AuthResponse {
  return {
    accessToken: `mock-access-${profile.id}`,
    refreshToken: `mock-refresh-${profile.id}`,
    tokenType: "Bearer",
    expiresIn: 900,
    user: {
      id: profile.id,
      fullName: profile.fullName,
      email: profile.email,
      role: profile.role,
    },
  };
}

/**
 * Auth & Profile service layer:
 * - Coordinates raw HTTP calls (`@/api/auth`) with Zustand session state (`@/stores/auth-store`).
 * - Automatically falls back to `@/const/mock-users` when NEXT_PUBLIC_USE_MOCK=true.
 */
export const authService = {
  async login(payload: LoginRequest): Promise<AuthResponse> {
    if (APP_CONFIG.useMock) {
      const normalizedEmail = payload.email.trim().toLowerCase();
      const matched = MOCK_USERS.find(
        (u) => u.email.toLowerCase() === normalizedEmail,
      );
      if (!matched) {
        throw new ApiError({
          message: "Email hoặc mật khẩu không đúng",
          status: 401,
          code: 100,
        });
      }
      if (matched.status !== "ACTIVE") {
        throw new ApiError({
          message: "Tài khoản đã bị vô hiệu hóa hoặc khóa",
          status: 403,
          code: 104,
        });
      }
      const session = buildMockSession(matched);
      useAuthStore.getState().setSession(session);
      return session;
    }

    const data = await authApi.login(payload);
    useAuthStore.getState().setSession(data);
    return data;
  },

  async register(payload: RegisterRequest): Promise<RegisterResponse> {
    if (APP_CONFIG.useMock) {
      return {
        userId: "mock-user-created",
        customerId: "mock-customer-created",
        fullName: payload.fullName,
        email: payload.email.toLowerCase(),
        role: "CUSTOMER",
        organizationName: payload.organizationName,
        customerType: payload.customerType,
      };
    }

    return authApi.register(payload);
  },

  async logout(): Promise<void> {
    const refreshToken = useAuthStore.getState().refreshToken;
    try {
      if (!APP_CONFIG.useMock && refreshToken) {
        await authApi.logout(refreshToken);
      }
    } finally {
      useAuthStore.getState().clearSession();
    }
  },

  async logoutAll(): Promise<void> {
    try {
      if (!APP_CONFIG.useMock) {
        await authApi.logoutAll();
      }
    } finally {
      useAuthStore.getState().clearSession();
    }
  },

  async forgotPassword(payload: ForgotPasswordRequest): Promise<MessageResponse> {
    if (APP_CONFIG.useMock) {
      return {
        message:
          "Nếu email tồn tại trong hệ thống, hướng dẫn đặt lại mật khẩu đã được gửi",
      };
    }

    return authApi.forgotPassword(payload);
  },

  async resetPassword(payload: ResetPasswordRequest): Promise<void> {
    if (APP_CONFIG.useMock) {
      return;
    }

    return authApi.resetPassword(payload);
  },

  async changePassword(payload: ChangePasswordRequest): Promise<void> {
    if (!APP_CONFIG.useMock) {
      await authApi.changePassword(payload);
    }
    useAuthStore.getState().clearSession();
  },

  async getProfile(): Promise<UserProfile> {
    if (APP_CONFIG.useMock) {
      const currentUser = useAuthStore.getState().user;
      const found =
        MOCK_USERS.find((u) => u.id === currentUser?.id) ?? MOCK_USERS[0];
      return {
        ...found,
        fullName: currentUser?.fullName ?? found.fullName,
      };
    }

    return authApi.getProfile();
  },

  async updateProfile(payload: UpdateProfileRequest): Promise<UserProfile> {
    if (APP_CONFIG.useMock) {
      const currentUser = useAuthStore.getState().user;
      const found =
        MOCK_USERS.find((u) => u.id === currentUser?.id) ?? MOCK_USERS[0];
      const updated: UserProfile = {
        ...found,
        fullName: payload.fullName,
        phone: payload.phone ?? null,
      };
      useAuthStore.getState().setUser({
        id: updated.id,
        fullName: updated.fullName,
        email: updated.email,
        role: updated.role,
      });
      return updated;
    }

    const updated = await authApi.updateProfile(payload);
    useAuthStore.getState().setUser({
      id: updated.id,
      fullName: updated.fullName,
      email: updated.email,
      role: updated.role,
    });
    return updated;
  },
};
