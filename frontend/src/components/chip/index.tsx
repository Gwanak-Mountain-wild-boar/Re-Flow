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
          ? 'border-transparent bg-[#7278e8] text-white'
          : 'hover:border-[#39425f] hover:text-white',
        className
      )}
    >
      {label}
    </button>
  );
}