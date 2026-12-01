"use client";

import * as THREE from "three";

export interface UmaThreePalette {
  obsidian: THREE.Color;
  midnight: THREE.Color;
  steel: THREE.Color;
  champagne: THREE.Color;
  ivory: THREE.Color;
  white: THREE.Color;
  background: THREE.Color;
  foreground: THREE.Color;
  accent: THREE.Color;
  border: THREE.Color;
}

const FALLBACK_CSS = {
  "--uma-obsidian": "#080d16",
  "--uma-midnight": "#101828",
  "--uma-steel": "#24354b",
  "--uma-champagne": "#c9b79c",
  "--uma-ivory": "#f4f1eb",
  "--uma-white": "#ffffff",
  "--background": "#080d16",
  "--foreground": "#f4f1eb",
  "--accent": "#c9b79c",
  "--border": "#344359",
} as const;

type TokenVar = keyof typeof FALLBACK_CSS;

function readColorToken(styles: CSSStyleDeclaration, name: TokenVar): THREE.Color {
  const raw = styles.getPropertyValue(name).trim();
  const value = raw || FALLBACK_CSS[name];
  try {
    return new THREE.Color(value);
  } catch {
    return new THREE.Color(FALLBACK_CSS[name]);
  }
}

/**
 * Reads approved UmaStar CSS custom properties from the active theme root
 * so WebGL scenes share the exact Midnight Luxury palette without hardcoded hex literals.
 */
export function readUmaThreePalette(root?: Element | null): UmaThreePalette {
  const target =
    root ??
    (typeof document !== "undefined"
      ? document.querySelector('[data-theme="cinematic"]') ?? document.documentElement
      : null);

  if (!target || typeof window === "undefined") {
    return {
      obsidian: new THREE.Color(FALLBACK_CSS["--uma-obsidian"]),
      midnight: new THREE.Color(FALLBACK_CSS["--uma-midnight"]),
      steel: new THREE.Color(FALLBACK_CSS["--uma-steel"]),
      champagne: new THREE.Color(FALLBACK_CSS["--uma-champagne"]),
      ivory: new THREE.Color(FALLBACK_CSS["--uma-ivory"]),
      white: new THREE.Color(FALLBACK_CSS["--uma-white"]),
      background: new THREE.Color(FALLBACK_CSS["--background"]),
      foreground: new THREE.Color(FALLBACK_CSS["--foreground"]),
      accent: new THREE.Color(FALLBACK_CSS["--accent"]),
      border: new THREE.Color(FALLBACK_CSS["--border"]),
    };
  }

  const styles = window.getComputedStyle(target);

  return {
    obsidian: readColorToken(styles, "--uma-obsidian"),
    midnight: readColorToken(styles, "--uma-midnight"),
    steel: readColorToken(styles, "--uma-steel"),
    champagne: readColorToken(styles, "--uma-champagne"),
    ivory: readColorToken(styles, "--uma-ivory"),
    white: readColorToken(styles, "--uma-white"),
    background: readColorToken(styles, "--background"),
    foreground: readColorToken(styles, "--foreground"),
    accent: readColorToken(styles, "--accent"),
    border: readColorToken(styles, "--border"),
  };
}
