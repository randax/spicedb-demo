"use client";

import { forwardRef } from "react";
import { cn } from "@/lib/styles";

export interface InputProps extends React.InputHTMLAttributes<HTMLInputElement> {
  error?: boolean;
}

const Input = forwardRef<HTMLInputElement, InputProps>(({ className, error, ...props }, ref) => {
  return (
    <input
      ref={ref}
      aria-invalid={error || undefined}
      className={cn(
        "input-field",
        error && "border-danger-500 focus:border-danger-500 focus:shadow-[0_0_0_3px_rgba(207,34,46,0.25)]",
        className
      )}
      {...props}
    />
  );
});

Input.displayName = "Input";
export default Input;
