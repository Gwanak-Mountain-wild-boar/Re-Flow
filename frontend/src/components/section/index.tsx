import type { ReactNode } from 'react';

interface SectionProps {
  title: string;
  description?: string;
  rightSlot?: ReactNode;
}

export default function Section({ title, description, rightSlot }: SectionProps) {
  return (
    <div className="mb-4 flex items-end justify-between gap-3">
      <div>
        <h2 className="section-title">{title}</h2>
        {description && <p className="section-description mt-1">{description}</p>}
      </div>
      {rightSlot}
    </div>
  );
}