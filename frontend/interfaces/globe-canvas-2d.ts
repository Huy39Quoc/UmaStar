import type { MutableRefObject } from "react";
import type { IllustrativeRoute } from "@/const";

export interface GlobeCanvas2DProps {
  routes: IllustrativeRoute[];
  paused: boolean;
  reducedMotion: boolean;
  /** When Three.js WebGL is active, 2D globe pauses rendering while keeping accessible interaction layer */
  hiddenByThree?: boolean;
  dragOffsetRef: MutableRefObject<number>;
  pitchOffsetRef: MutableRefObject<number>;
  manualControlRef: MutableRefObject<boolean>;
  scrollProgressRef: MutableRefObject<number>;
}
