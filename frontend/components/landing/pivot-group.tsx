"use client";

import type { PivotGroupProps } from "@/interfaces/pivot-group";

export function PivotGroup({
  px,
  py,
  className,
  opacity,
  children,
}: PivotGroupProps) {
  return (
    <g transform={`translate(${px} ${py})`} opacity={opacity}>
      <g className={className}>
        <g transform={`translate(${-px} ${-py})`}>{children}</g>
      </g>
    </g>
  );
}
