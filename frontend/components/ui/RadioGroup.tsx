"use client";

import { cn } from "@/lib/styles";

interface RadioOption {
  value: string;
  label: string;
  description?: string;
}

interface RadioGroupProps {
  name: string;
  options: RadioOption[];
  value: string;
  onChange: (value: string) => void;
  className?: string;
}

export default function RadioGroup({ name, options, value, onChange, className }: RadioGroupProps) {
  return (
    <div className={cn("space-y-2", className)}>
      {options.map((option) => (
        <label key={option.value} className="flex items-start gap-3 cursor-pointer p-2 rounded-md hover:bg-[var(--color-surface)]">
          <input
            type="radio"
            name={name}
            value={option.value}
            checked={value === option.value}
            onChange={() => onChange(option.value)}
            className="mt-0.5 h-4 w-4 border-[var(--color-border)] text-primary-600 focus:ring-primary-500"
          />
          <div>
            <div className="text-sm font-medium text-[var(--color-text)]">{option.label}</div>
            {option.description && (
              <div className="text-xs text-[var(--color-text-muted)]">{option.description}</div>
            )}
          </div>
        </label>
      ))}
    </div>
  );
}
