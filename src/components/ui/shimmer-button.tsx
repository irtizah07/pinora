import type { AnchorHTMLAttributes, ReactNode } from "react";

interface ShimmerButtonProps extends AnchorHTMLAttributes<HTMLAnchorElement> {
  children: ReactNode;
}

export function ShimmerButton({ children, className = "", ...props }: ShimmerButtonProps) {
  return (
    <a className={`shimmer-button ${className}`} {...props}>
      <span>{children}</span>
    </a>
  );
}
