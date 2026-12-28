import type { ReactNode } from "react";

export interface FileLinkProps {
  url: string;
  className?: string;
  children: ReactNode;
}

export interface StoredPhotoProps {
  url: string;
  label: string;
  className?: string;
  children?: ReactNode;
}

export interface PhotoStripProps {
  urls: string[];
}
