import { useRef, type ReactNode } from "react";
import { motion, useInView, type MotionProps } from "motion/react";

interface BlurFadeProps extends MotionProps {
  children: ReactNode;
  className?: string;
  delay?: number;
  duration?: number;
  offset?: number;
  inView?: boolean;
  direction?: "up" | "down" | "left" | "right";
}

export function BlurFade({
  children,
  className,
  delay = 0,
  duration = 0.55,
  offset = 18,
  inView = true,
  direction = "up",
  ...props
}: BlurFadeProps) {
  const ref = useRef<HTMLDivElement>(null);
  const visible = useInView(ref, { once: true, margin: "-60px" });
  const axis = direction === "left" || direction === "right" ? "x" : "y";
  const distance = direction === "left" || direction === "up" ? offset : -offset;

  return (
    <motion.div
      ref={ref}
      initial={{ opacity: 0, filter: "blur(8px)", [axis]: distance }}
      animate={!inView || visible ? { opacity: 1, filter: "blur(0px)", [axis]: 0 } : {}}
      transition={{ duration, delay, ease: [0.22, 1, 0.36, 1] }}
      className={className}
      {...props}
    >
      {children}
    </motion.div>
  );
}
