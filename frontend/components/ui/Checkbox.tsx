"use client";

import { forwardRef } from "react";
import { cn } from "@/lib/styles";

export interface CheckboxProps extends React.InputHTMLAttributes<HTMLInputElement> {
  label?: string;
}

const Checkbox = forwardRef<HTMLInputElement, CheckboxProps>(
  ({ className, label, id, ...props }, ref) => {
    return (
      <label htmlFor={id} className="inline-flex items-center gap-2 cursor-pointer">
        <input
          ref={ref}
          type="checkbox"
          id={id}
          className={cn(
            "h-4 w-4 rounded border-[var(--color-border)] text-primary-600 focus:ring-primary-500",
            className
          )}
          {...props}
        />
        {label && <span className="text-sm text-[var(--color-text)]">{label}</span>}
      </label>
    );
  }
);

Checkbox.displayName = "Checkbox";
export default Checkbox;
