import type { RefObject } from "react";

export interface CloudinaryVideoProps {
  url: string;
  className: string;
  autoPlay: boolean;
  videoRef?: RefObject<HTMLVideoElement | null>;
  onReady?: () => void;
  onError?: () => void;
}
