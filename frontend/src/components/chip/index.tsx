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
          : 'hover:border-[var(--border)] hover:text-[var(--foreground)]',
        className
      )}
      style={active ? { background: 'linear-gradient(90deg, var(--primary) 0%, var(--primary-strong) 100%)', color: '#ffffff' } : undefined}
    >
      {label}
    </button>
  );
}
