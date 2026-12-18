import type { ButtonHTMLAttributes, ReactNode } from "react";

interface ShimmerButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  children: ReactNode;
}

export function ShimmerButton({ children, className = "", ...props }: ShimmerButtonProps) {
  return (
    <button className={`shimmer-button ${className}`} {...props}>
      <span>{children}</span>
    </button>
  );
}
