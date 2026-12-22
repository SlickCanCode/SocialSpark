'use client';

import React, { useRef, useState } from 'react';
import { Chip } from '@/components/ui/Chip';

export interface ChipPickerProps {
  baseOptions: readonly string[];
  selected: string[];
  placeholder: string;
  onToggle: (item: string) => void;
  onAdd: (item: string) => void;
  className?: string;
}

export function ChipPicker({
  baseOptions,
  selected,
  placeholder,
  onToggle,
  onAdd,
  className = 'mt-3',
}: ChipPickerProps) {
  const [customValue, setCustomValue] = useState('');
  const inputRef = useRef<HTMLInputElement>(null);

  const allItems = [
    ...baseOptions,
    ...selected.filter((item) => !baseOptions.includes(item)),
  ];

  const handleKeyDown = (event: React.KeyboardEvent<HTMLInputElement>) => {
    if (event.key !== 'Enter') return;
    event.preventDefault();
    const trimmed = customValue.trim();
    if (!trimmed) return;
    onAdd(trimmed);
    setCustomValue('');
    inputRef.current?.focus();
  };

  return (
    <div className={`flex flex-wrap gap-2 ${className}`}>
      {allItems.map((item) => (
        <Chip
          key={item}
          selected={selected.includes(item)}
          onClick={() => onToggle(item)}
        >
          {item}
        </Chip>
      ))}
      <input
        ref={inputRef}
        type="text"
        value={customValue}
        onChange={(event) => setCustomValue(event.target.value)}
        onKeyDown={handleKeyDown}
        placeholder={placeholder}
        maxLength={30}
        aria-label={placeholder}
        className="h-9 w-[140px] focus:w-[190px] rounded-full border border-dashed border-line bg-transparent text-ink text-[14px] px-3.5 transition-[width,border-color,box-shadow] duration-250 focus:border-ink focus:shadow-[0_0_0_4px_color-mix(in_srgb,var(--gold)_30%,transparent)] placeholder:text-mute"
      />
    </div>
  );
}
