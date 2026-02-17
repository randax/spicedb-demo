"use client";

import { forwardRef } from "react";
import { cn } from "@/lib/styles";

export interface TextareaProps extends React.TextareaHTMLAttributes<HTMLTextAreaElement> {
  error?: boolean;
}

const Textarea = forwardRef<HTMLTextAreaElement, TextareaProps>(({ className, error, ...props }, ref) => {
  return (
    <textarea
      ref={ref}
      aria-invalid={error || undefined}
      className={cn(
        "input-field min-h-[120px] resize-y py-2",
        error && "border-danger-500 focus:border-danger-500 focus:shadow-[0_0_0_3px_rgba(207,34,46,0.25)]",
        className
      )}
      {...props}
    />
  );
});

Textarea.displayName = "Textarea";
export default Textarea;
