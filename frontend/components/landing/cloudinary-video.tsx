"use client";

import type { CloudinaryVideoProps } from "@/interfaces/cloudinary-video";

function toCloudinaryOptimizedVideoUrl(url: string): string | null {
  const marker = "/video/upload/";
  const idx = url.indexOf(marker);
  if (idx === -1 || url.includes("/video/upload/f_auto")) return null;
  return `${url.slice(0, idx + marker.length)}f_auto,q_auto:best/${url.slice(idx + marker.length)}`;
}

export function CloudinaryVideo({
  url,
  className,
  autoPlay,
  videoRef,
  onReady,
  onError,
}: CloudinaryVideoProps) {
  const optimizedUrl = toCloudinaryOptimizedVideoUrl(url);
  return (
    <video
      ref={videoRef}
      autoPlay={autoPlay}
      muted
      loop
      playsInline
      preload="auto"
      onLoadedData={onReady}
      onCanPlay={onReady}
      onPlaying={onReady}
      onError={onError}
      className={className}
      aria-hidden="true"
    >
      {optimizedUrl && <source src={optimizedUrl} />}
      <source src={url} type="video/mp4" />
    </video>
  );
}
