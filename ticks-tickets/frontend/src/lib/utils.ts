import { clsx, type ClassValue } from "clsx";
import { format, isValid } from "date-fns";
import { twMerge } from "tailwind-merge";

export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs));
}

export function formatSafeDate(
  value: Date | string | number | null | undefined,
  pattern: string,
  fallback = "TBD",
): string {
  if (value === null || value === undefined || value === "") {
    return fallback;
  }
  const parsed = value instanceof Date ? value : new Date(value);
  if (!isValid(parsed)) {
    return fallback;
  }
  return format(parsed, pattern);
}
