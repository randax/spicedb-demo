"use client";

import { useState, useRef, useEffect, useCallback } from "react";

export interface SearchableDropdownOption {
  id: string;
  label: string;
}

interface SearchableDropdownProps {
  options: SearchableDropdownOption[];
  value: string;
  onChange: (value: string) => void;
  onSearch: (query: string) => void;
  placeholder?: string;
  loading?: boolean;
  className?: string;
}

export default function SearchableDropdown({
  options,
  value,
  onChange,
  onSearch,
  placeholder = "Search...",
  loading = false,
  className = "",
}: SearchableDropdownProps) {
  const [isOpen, setIsOpen] = useState(false);
  const [inputValue, setInputValue] = useState(value);
  const [highlightedIndex, setHighlightedIndex] = useState(-1);
  const containerRef = useRef<HTMLDivElement>(null);
  const inputRef = useRef<HTMLInputElement>(null);
  const debounceRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const labelCacheRef = useRef<Map<string, string>>(new Map());

  useEffect(() => {
    for (const option of options) {
      labelCacheRef.current.set(option.id, option.label);
    }
  }, [options]);

  useEffect(() => {
    const cachedLabel = labelCacheRef.current.get(value);
    setInputValue(cachedLabel || value);
  }, [value]);

  useEffect(() => {
    function handleClickOutside(e: MouseEvent) {
      if (containerRef.current && !containerRef.current.contains(e.target as Node)) {
        setIsOpen(false);
      }
    }
    document.addEventListener("mousedown", handleClickOutside);
    return () => document.removeEventListener("mousedown", handleClickOutside);
  }, []);

  const handleInputChange = useCallback(
    (e: React.ChangeEvent<HTMLInputElement>) => {
      const val = e.target.value;
      setInputValue(val);
      onChange(val);
      setIsOpen(true);
      setHighlightedIndex(-1);

      if (debounceRef.current) clearTimeout(debounceRef.current);
      debounceRef.current = setTimeout(() => {
        onSearch(val);
      }, 300);
    },
    [onChange, onSearch]
  );

  const handleSelect = useCallback(
    (option: SearchableDropdownOption) => {
      labelCacheRef.current.set(option.id, option.label);
      setInputValue(option.label);
      onChange(option.id);
      setIsOpen(false);
      setHighlightedIndex(-1);
    },
    [onChange]
  );

  const handleKeyDown = useCallback(
    (e: React.KeyboardEvent) => {
      if (!isOpen) {
        if (e.key === "ArrowDown" || e.key === "Enter") {
          setIsOpen(true);
          e.preventDefault();
        }
        return;
      }

      switch (e.key) {
        case "ArrowDown":
          e.preventDefault();
          setHighlightedIndex((prev) =>
            prev < options.length - 1 ? prev + 1 : prev
          );
          break;
        case "ArrowUp":
          e.preventDefault();
          setHighlightedIndex((prev) => (prev > 0 ? prev - 1 : -1));
          break;
        case "Enter":
          e.preventDefault();
          if (highlightedIndex >= 0 && highlightedIndex < options.length) {
            handleSelect(options[highlightedIndex]);
          }
          break;
        case "Escape":
          setIsOpen(false);
          setHighlightedIndex(-1);
          break;
      }
    },
    [isOpen, options, highlightedIndex, handleSelect]
  );

  return (
    <div ref={containerRef} className={`relative ${className}`}>
      <div className="relative">
        <input
          ref={inputRef}
          type="text"
          value={inputValue}
          onChange={handleInputChange}
          onFocus={() => {
            setIsOpen(true);
            onSearch(inputValue);
          }}
          onKeyDown={handleKeyDown}
          placeholder={placeholder}
          className="w-full text-sm rounded-md border border-[var(--color-border)] bg-[var(--color-bg)] px-2 py-1.5 pr-7"
        />
        {loading && (
          <div className="absolute right-2 top-1/2 -translate-y-1/2">
            <div className="animate-spin h-3.5 w-3.5 border-2 border-primary-600 border-t-transparent rounded-full" />
          </div>
        )}
      </div>

      {isOpen && (
        <div className="absolute z-50 w-full mt-1 max-h-48 overflow-auto rounded-md border border-[var(--color-border)] bg-[var(--color-bg)] shadow-lg">
          {options.length === 0 ? (
            <div className="px-3 py-2 text-xs text-[var(--color-text-muted)]">
              {loading ? "Searching..." : "No results found"}
            </div>
          ) : (
            options.map((option, index) => (
              <button
                key={option.id}
                type="button"
                onClick={() => handleSelect(option)}
                className={`w-full text-left px-3 py-1.5 text-sm hover:bg-[var(--color-surface)] transition-colors ${
                  index === highlightedIndex ? "bg-[var(--color-surface)]" : ""
                } ${option.id === value ? "font-medium text-primary-600" : ""}`}
              >
                <div className="truncate">{option.label}</div>
              </button>
            ))
          )}
        </div>
      )}
    </div>
  );
}
