import { ChevronLeft } from 'lucide-react';
import { cn } from '@/utils/cn';

interface HeaderProps {
  title: string;
  onBack?: () => void;
  rightSlot?: React.ReactNode;
  className?: string;
}

export default function Header({ title, onBack, rightSlot, className }: HeaderProps) {
  return (
    <header
      className={cn(
        'sticky top-0 z-30 flex h-14 items-center justify-between px-4 backdrop-blur',
        className
      )}
      style={{ borderBottom: '1px solid var(--border)', background: 'rgba(10, 14, 24, 0.95)' }}
    >
      <div className="flex w-10 items-center justify-start">
        {onBack && (
          <button
            type="button"
            onClick={onBack}
            className="flex h-9 w-9 items-center justify-center rounded-full text-white transition hover:bg-white/5"
          >
            <ChevronLeft size={20} />
          </button>
        )}
      </div>

      <h1 style={{ fontSize: 'var(--font-h2)', fontWeight: 'var(--weight-semibold)', color: '#ffffff' }}>{title}</h1>

      <div className="flex w-10 items-center justify-end">{rightSlot}</div>
    </header>
  );
}