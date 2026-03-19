import { cn } from '@/utils/cn';

interface ChipProps {
  label: string;
  active?: boolean;
  onClick?: () => void;
  className?: string;
}

export default function Chip({ label, active = false, onClick, className }: ChipProps) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={cn(
        'chip-base transition',
        active
          ? 'border-transparent text-white'
          : 'hover:border-[var(--border)] hover:text-white',
        className
      )}
      style={active ? { background: 'var(--primary)' } : undefined}
    >
      {label}
    </button>
  );
}