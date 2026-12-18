import type { HTMLAttributes, ReactNode } from "react";

export function BentoGrid({ children, className = "", ...props }: HTMLAttributes<HTMLDivElement>) {
  return <div className={`bento-grid ${className}`} {...props}>{children}</div>;
}

export function BentoCard({
  children,
  className = "",
  ...props
}: HTMLAttributes<HTMLDivElement> & { children: ReactNode }) {
  return <article className={`bento-card ${className}`} {...props}>{children}</article>;
}
