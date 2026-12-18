import { useState, type ReactNode, type PointerEvent } from "react";
import { motion, useMotionTemplate, useMotionValue } from "motion/react";

interface MagicCardProps {
  children: ReactNode;
  className?: string;
  gradientColor?: string;
  gradientSize?: number;
}

export function MagicCard({
  children,
  className = "",
  gradientColor = "rgba(250, 204, 21, .16)",
  gradientSize = 260,
}: MagicCardProps) {
  const x = useMotionValue(-gradientSize);
  const y = useMotionValue(-gradientSize);
  const [active, setActive] = useState(false);
  const background = useMotionTemplate`radial-gradient(${gradientSize}px circle at ${x}px ${y}px, ${gradientColor}, transparent 72%)`;

  function move(event: PointerEvent<HTMLDivElement>) {
    const bounds = event.currentTarget.getBoundingClientRect();
    x.set(event.clientX - bounds.left);
    y.set(event.clientY - bounds.top);
  }

  return (
    <motion.div
      onPointerMove={move}
      onPointerEnter={() => setActive(true)}
      onPointerLeave={() => setActive(false)}
      className={`magic-card relative isolate overflow-hidden ${className}`}
    >
      <motion.div
        aria-hidden="true"
        className="pointer-events-none absolute inset-0 -z-10 transition-opacity duration-300"
        style={{ background, opacity: active ? 1 : 0 }}
      />
      {children}
    </motion.div>
  );
}
