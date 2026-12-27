import type { ReactNode } from "react";

export interface PageHeaderProps {
  title: string;
  description?: string;
  actions?: ReactNode;
}

export interface TabsProps<T extends string> {
  value: T;
  options: { value: T; label: string }[];
  onChange: (value: T) => void;
}

export interface LoadStateProps {
  error: string | null;
  onRetry: () => void;
}

export interface FactProps {
  label: string;
  value: ReactNode;
  hint?: string | null;
}
