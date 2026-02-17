"use client";

import { forwardRef } from "react";
import { cn } from "@/lib/styles";

export interface ButtonProps extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: "default" | "primary" | "danger" | "invisible" | "secondary" | "ghost";
  size?: "sm" | "md" | "lg";
  loading?: boolean;
}

const Button = forwardRef<HTMLButtonElement, ButtonProps>(
  ({ className, variant = "default", size = "md", loading, disabled, children, ...props }, ref) => {
    const variantClass = {
      default: "btn-default",
      primary: "btn-primary",
      danger: "btn-danger",
      invisible: "btn-invisible",
      secondary: "btn-secondary",
      ghost: "btn-ghost",
    }[variant];

    const sizeClass = {
      sm: "min-h-7 px-2.5 text-xs",
      md: "min-h-8 px-3 text-sm",
      lg: "min-h-10 px-4 text-sm",
    }[size];

    return (
      <button
        ref={ref}
        className={cn("btn", variantClass, sizeClass, className)}
        disabled={disabled || loading}
        {...props}
      >
        {loading && (
          <svg className="h-4 w-4 animate-spin" viewBox="0 0 24 24" aria-hidden="true">
            <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="4" fill="none" />
            <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 0 1 8-8V0C5.373 0 0 5.373 0 12h4z" />
          </svg>
        )}
        {children}
      </button>
    );
  }
);

Button.displayName = "Button";
export default Button;
