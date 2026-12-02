import type { MutableRefObject, ReactNode } from "react";
import type { IllustrativeRoute } from "@/const";

export interface FlightWorldProps {
  routes: IllustrativeRoute[];
  paused: boolean;
  heroMediaNode?: ReactNode;
  careMediaNode?: ReactNode;
  globeOverlayNode?: ReactNode;
  journeyMediaNode?: ReactNode;
  /** Refs passed from parent so flight loop can synchronize DOM text transforms without React re-renders */
  sectionIds: readonly string[];
  copyElementsRef: MutableRefObject<Array<HTMLElement | null>>;
  scrollProgressRef: MutableRefObject<number>;
  dragOffsetRef: MutableRefObject<number>;
  pitchOffsetRef: MutableRefObject<number>;
  onChapterChange: (chapterIndex: number) => void;
  onWebglStateChange: (active: boolean) => void;
  goToChapterRef: MutableRefObject<((index: number) => void) | null>;
}
