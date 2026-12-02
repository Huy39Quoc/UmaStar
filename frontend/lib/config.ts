export const APP_CONFIG = {
  apiBaseUrl:
    process.env.NEXT_PUBLIC_API_BASE_URL?.replace(/\/+$/, "") ||
    "http://localhost:8080/api/v1",
  useMock: process.env.NEXT_PUBLIC_USE_MOCK === "true",
  heroVideoUrl:
    process.env.NEXT_PUBLIC_HERO_VIDEO_URL ||
    "https://res.cloudinary.com/dnffwtznl/video/upload/v1796141284/11597613-hd_1920_1080_50fps_2_pdaxy0.mp4",
  careVideoUrl:
    process.env.NEXT_PUBLIC_CARE_VIDEO_URL ||
    "https://res.cloudinary.com/dnffwtznl/video/upload/v1796143581/12182534-hd_1920_1080_60fps_unlofk.mp4",
  journeyVideoUrl:
    process.env.NEXT_PUBLIC_JOURNEY_VIDEO_URL ||
    "https://res.cloudinary.com/dnffwtznl/video/upload/v1796220200/5596202-hd_720_1310_38fps_w7puvs.mp4",
  appName: "UmaStar",
  tagline: "Beyond borders. With care.",
} as const;
