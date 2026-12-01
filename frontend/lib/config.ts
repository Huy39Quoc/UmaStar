export const APP_CONFIG = {
  apiBaseUrl:
    process.env.NEXT_PUBLIC_API_BASE_URL?.replace(/\/+$/, "") ||
    "http://localhost:8080/api/v1",
  useMock: process.env.NEXT_PUBLIC_USE_MOCK === "true",
  appName: "UmaStar",
  tagline: "Beyond borders. With care.",
} as const;
