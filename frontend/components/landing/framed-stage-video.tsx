"use client";

import { CloudinaryVideo } from "@/components/landing/cloudinary-video";
import type { FramedStageVideoProps } from "@/interfaces/framed-stage-video";

export function FramedStageVideo({
  url,
  autoPlay,
}: FramedStageVideoProps) {
  if (!url) return null;
  return (
    <div className="uma-media-frame">
      <CloudinaryVideo
        url={url}
        autoPlay={autoPlay}
        className="uma-media-video"
      />
      <div className="uma-media-vignette" aria-hidden="true" />
    </div>
  );
}
